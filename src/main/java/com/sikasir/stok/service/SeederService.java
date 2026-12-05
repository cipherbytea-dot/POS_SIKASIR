package com.sikasir.stok.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import com.sikasir.stok.dao.AuditLogDao;
import com.sikasir.stok.dao.KategoriDao;
import com.sikasir.stok.dao.PembelianDao;
import com.sikasir.stok.dao.PenjualanDao;
import com.sikasir.stok.dao.ProdukDao;
import com.sikasir.stok.dao.SesiKasirDao;
import com.sikasir.stok.dao.SupplierDao;
import com.sikasir.stok.db.DbException;
import com.sikasir.stok.db.Koneksi;
import com.sikasir.stok.db.Tx;
import com.sikasir.stok.model.AuditLog;
import com.sikasir.stok.model.Kategori;
import com.sikasir.stok.model.Pembelian;
import com.sikasir.stok.model.PembelianDetail;
import com.sikasir.stok.model.Penjualan;
import com.sikasir.stok.model.PenjualanDetail;
import com.sikasir.stok.model.Produk;
import com.sikasir.stok.util.FormatUang;

/**
 * Seeder data demo agar layar (Fase 4) dan demo ke klien langsung berisi data realistis (PLAN §3.6).
 *
 * <p>Selalu dijalankan MANUAL (nanti lewat layar Pengaturan); TIDAK PERNAH otomatis.
 * Dibatalkan bila tabel produk sudah berisi data, agar tidak menimpa/mencampur data asli.
 *
 * <p>Catatan kesetiaan terhadap foto: nominal penting dipertahankan persis
 * (nota INV-2026-0452 = Rp 643.200 / 144 pcs; penjualan penutup senilai Rp 23.000 tunai Rp 50.000
 * kembali Rp 27.000; opname Roma 24→19 = Rp 34.000 kerugian; selisih sesi #4 = kurang Rp 12.000;
 * pengeluaran Rp 45.000; VOID "Salah input jumlah barang" senilai Rp 18.000).
 * Nomor struk/nota foto tidak direproduksi persis — nomor di-generate berurutan oleh database.
 * Angka agregat per halaman foto boleh berbeda (PLAN §3.6: penyamaan per halaman = urusan F4.5).
 */
public class SeederService {

    private final Supplier<Connection> bukaKoneksi;

    public SeederService() {
        this(Koneksi::buka);
    }

    /** Konstruktor paket-privat untuk pengujian. */
    SeederService(Supplier<Connection> bukaKoneksi) {
        this.bukaKoneksi = bukaKoneksi;
    }

    public record HasilSeed(int kategori, int supplier, int produk, int nota, int penjualan, int sesi) {
    }

    private record BarisBeli(String produk, String satuan, int qty, long harga) {
    }

    private record ItemJual(String produk, int qty) {
    }

    private record PenjualanDef(String waktu, List<ItemJual> item, long tunai, boolean diVoid) {
    }

    private record SesiDef(String tanggal, long modal, List<PenjualanDef> penjualan,
                           Long pengeluaran, String catatanPengeluaran,
                           Long selisih, String catatanSelisih) {
    }

    public HasilSeed muatDataDemo() {
        try (Connection k = bukaKoneksi.get()) {
            return Tx.jalan(k, kn -> {
                if (new ProdukDao(kn).hitung(null, null) > 0) {
                    throw new ServiceException(
                            "Database sudah berisi produk — seeder demo dibatalkan agar data tidak tercampur.");
                }
                return seed(kn);
            });
        } catch (SQLException e) {
            throw new DbException("Gagal memuat data demo", e);
        }
    }

    private HasilSeed seed(Connection k) {
        KategoriDao kategoriDao = new KategoriDao(k);
        SupplierDao supplierDao = new SupplierDao(k);
        ProdukDao produkDao = new ProdukDao(k);
        PembelianDao pembelianDao = new PembelianDao(k);
        PenjualanDao penjualanDao = new PenjualanDao(k);
        SesiKasirDao sesiDao = new SesiKasirDao(k);
        AuditLogDao auditLogDao = new AuditLogDao(k);

        // ---------- Kategori (6 aktif) ----------
        Map<String, Long> kat = new LinkedHashMap<>();
        String[][] kategori = {
                {"Minuman", "#1B61C9"}, {"Makanan", "#16A34A"}, {"Snack", "#F59E0B"},
                {"Sembako", "#8B5CF6"}, {"Lainnya", "#64748B"}, {"Rumah Tangga", "#0D9488"},
        };
        int urutan = 1;
        for (String[] kRow : kategori) {
            Kategori model = new Kategori();
            model.setNama(kRow[0]);
            model.setWarnaHex(kRow[1]);
            model.setUrutan(urutan++);
            model.setAktif(true);
            kat.put(kRow[0], kategoriDao.insert(model));
        }

        // ---------- Supplier (4) ----------
        Map<String, Long> sup = new LinkedHashMap<>();
        for (String nama : List.of("PT Sumber Snack Nusantara", "CV Tirta Jaya Grosir",
                "UD Berkah Sembako Kuningan", "Toko Grosir Makmur Jaya")) {
            com.sikasir.stok.model.Supplier model = new com.sikasir.stok.model.Supplier();
            model.setNama(nama);
            model.setAktif(true);
            sup.put(nama, supplierDao.insert(model));
        }

        // ---------- Produk (12 SKU dari PLAN §3.6; stok/hpp awal 0, diisi pembelian) ----------
        record ProdukDemo(String nama, long harga, Integer rasio, int minStok, String exp, String barcode, String kat) {
        }
        List<ProdukDemo> daftarProduk = List.of(
                new ProdukDemo("Aqua Botol 600 ml", 400_000, 24, 10, "2027-06-15", "8992772011015", "Minuman"),
                new ProdukDemo("Indomie Goreng Original", 350_000, 48, 15, "2027-03-20", "8996001600310", "Makanan"),
                new ProdukDemo("Teh Pucuk Harum 350 ml", 450_000, 24, 10, "2027-02-10", "8999000600209", "Minuman"),
                new ProdukDemo("Chitato Sapi Panggang 68g", 1_150_000, 12, 10, "2026-12-28", "8998919111223", "Snack"),
                new ProdukDemo("Ultra Milk Cokelat 250 ml", 700_000, 24, 10, "2026-12-14", "8998009010101", "Minuman"),
                new ProdukDemo("Roma Malkist Crackers 135g", 900_000, 20, 10, "2027-04-05", "8990013010212", "Snack"),
                new ProdukDemo("Kopi Kapal Api Special 165g", 1_650_000, 20, 10, "2027-08-18", "8991002101128", "Minuman"),
                new ProdukDemo("Kecap Bango Manis 210 ml", 1_400_000, 12, 10, "2026-12-09", "8999589110177", "Sembako"),
                new ProdukDemo("SilverQueen Chunky Bar 95g", 2_450_000, 12, 10, "2027-05-30", "8991007788990", "Snack"),
                new ProdukDemo("Nabati Wafer Keju 115g", 850_000, 20, 10, "2027-01-20", "8992765432100", "Snack"),
                new ProdukDemo("Beras Ramos Setra 5 kg", 7_400_000, null, 5, null, null, "Sembako"),
                new ProdukDemo("Tisu Paseo Elegant 250s", 1_300_000, 12, 10, null, "8991234567890", "Rumah Tangga"));
        Map<String, Long> produkIds = new LinkedHashMap<>();
        for (ProdukDemo pd : daftarProduk) {
            Produk p = new Produk();
            p.setNama(pd.nama());
            p.setKategoriId(kat.get(pd.kat()));
            p.setHargaJual(pd.harga());
            p.setStokPcs(0);
            p.setRasioKonversi(pd.rasio());
            p.setHppTerkini(0);
            p.setStokMinimum(pd.minStok());
            p.setTanggalExpired(pd.exp());
            p.setBarcode(pd.barcode());
            p.setAktif(true);
            produkIds.put(pd.nama(), produkDao.insert(p));
        }

        // ---------- Pembelian (9 nota, mundur tanggal, stok & HPP bergerak) ----------
        record NotaDef(String tanggal, String nomor, String supplier, List<BarisBeli> baris) {
        }
        List<NotaDef> notaList = List.of(
                new NotaDef("2026-11-19", "MK-77001", "Toko Grosir Makmur Jaya", List.of(
                        new BarisBeli("Tisu Paseo Elegant 250s", "DUS", 10, 8_400_000))),
                new NotaDef("2026-11-21", "TJ-88310", "CV Tirta Jaya Grosir", List.of(
                        new BarisBeli("Ultra Milk Cokelat 250 ml", "DUS", 2, 12_480_000))),
                new NotaDef("2026-11-23", "MK-77150", "Toko Grosir Makmur Jaya", List.of(
                        new BarisBeli("Beras Ramos Setra 5 kg", "PCS", 4, 6_200_000))),
                new NotaDef("2026-11-25", "INV-2026-0452", "PT Sumber Snack Nusantara", List.of(
                        new BarisBeli("Aqua Botol 600 ml", "DUS", 3, 5_966_400),
                        new BarisBeli("Chitato Sapi Panggang 68g", "DUS", 2, 10_680_000),
                        new BarisBeli("Ultra Milk Cokelat 250 ml", "DUS", 2, 12_480_000))),
                new NotaDef("2026-11-26", "MK-77310", "Toko Grosir Makmur Jaya", List.of(
                        new BarisBeli("Beras Ramos Setra 5 kg", "PCS", 8, 6_200_000),
                        new BarisBeli("Roma Malkist Crackers 135g", "DUS", 5, 13_600_000))),
                new NotaDef("2026-11-28", "INV-2026-0432", "PT Sumber Snack Nusantara", List.of(
                        new BarisBeli("Aqua Botol 600 ml", "DUS", 2, 5_966_400),
                        new BarisBeli("Indomie Goreng Original", "DUS", 4, 12_720_000),
                        new BarisBeli("Kopi Kapal Api Special 165g", "DUS", 1, 26_400_000))),
                new NotaDef("2026-11-30", "KM-2026-119", "UD Berkah Sembako Kuningan", List.of(
                        new BarisBeli("Kecap Bango Manis 210 ml", "DUS", 2, 12_960_000),
                        new BarisBeli("Teh Pucuk Harum 350 ml", "DUS", 2, 7_440_000))),
                new NotaDef("2026-12-01", "TJ-88412", "CV Tirta Jaya Grosir", List.of(
                        new BarisBeli("Teh Pucuk Harum 350 ml", "DUS", 2, 7_440_000),
                        new BarisBeli("SilverQueen Chunky Bar 95g", "DUS", 2, 21_360_000))),
                new NotaDef("2026-12-02", "INV-2026-0458", "PT Sumber Snack Nusantara", List.of(
                        new BarisBeli("Nabati Wafer Keju 115g", "DUS", 2, 11_000_000),
                        new BarisBeli("Chitato Sapi Panggang 68g", "DUS", 1, 10_680_000))));
        for (NotaDef nota : notaList) {
            buatNota(k, pembelianDao, produkDao, produkIds, sup.get(nota.supplier()), 2L,
                    nota.tanggal(), nota.nomor(), nota.baris());
        }

        // ---------- Sesi & penjualan (5 sesi: #08-#11 TUTUP, #12 AKTIF) ----------
        // kode tunai = Rp uang yang diserahkan pelanggan (sen); total dihitung dari harga master
        String aqua = "Aqua Botol 600 ml";
        String indomie = "Indomie Goreng Original";
        String pucuk = "Teh Pucuk Harum 350 ml";
        String roma = "Roma Malkist Crackers 135g";
        String queen = "SilverQueen Chunky Bar 95g";
        String beras = "Beras Ramos Setra 5 kg";
        String tisu = "Tisu Paseo Elegant 250s";

        List<SesiDef> sesiDefs = List.of(
                new SesiDef("2026-11-28", 30_000_000L, List.of(
                        new PenjualanDef("2026-11-28 12:23:00",
                                List.of(new ItemJual(aqua, 2), new ItemJual(indomie, 3)), 2_000_000L, false),
                        new PenjualanDef("2026-11-28 15:41:00",
                                List.of(new ItemJual(pucuk, 2)), 1_000_000L, false)),
                        null, null, 0L, null),
                new SesiDef("2026-11-29", 30_000_000L, List.of(
                        new PenjualanDef("2026-11-29 09:15:00",
                                List.of(new ItemJual(indomie, 5)), 2_000_000L, false),
                        new PenjualanDef("2026-11-29 12:30:00",
                                List.of(new ItemJual(aqua, 3), new ItemJual(roma, 1)), 2_100_000L, false)),
                        null, null, -500_000L, "Selisih kurang Rp 5.000 — uang laci kurang saat dihitung"),
                new SesiDef("2026-11-30", 30_000_000L, List.of(
                        new PenjualanDef("2026-11-30 11:05:00",
                                List.of(new ItemJual(pucuk, 3), new ItemJual(indomie, 2)), 2_100_000L, false),
                        new PenjualanDef("2026-11-30 16:20:00",
                                List.of(new ItemJual(queen, 1)), 2_500_000L, false)),
                        null, null, 0L, null),
                new SesiDef("2026-12-01", 30_000_000L, List.of(
                        new PenjualanDef("2026-12-01 08:47:00",
                                List.of(new ItemJual(beras, 1)), 7_500_000L, false),
                        new PenjualanDef("2026-12-01 12:12:00",
                                List.of(new ItemJual(aqua, 1), new ItemJual(pucuk, 1), new ItemJual(tisu, 1)),
                                2_200_000L, false),
                        new PenjualanDef("2026-12-01 15:33:00",
                                List.of(new ItemJual(aqua, 1), new ItemJual(indomie, 4)), 2_000_000L, true)),
                        4_500_000L, "Beli plastik & lakban",
                        -1_200_000L, "Kurang Rp 12.000 — uang laci kurang saat dihitung"),
                new SesiDef("2026-12-02", 30_000_000L, List.of(
                        new PenjualanDef("2026-12-02 10:02:00",
                                List.of(new ItemJual(aqua, 1), new ItemJual(indomie, 1)), 1_000_000L, false),
                        new PenjualanDef("2026-12-02 19:48:00",
                                List.of(new ItemJual(aqua, 2), new ItemJual(indomie, 3), new ItemJual(pucuk, 1)),
                                5_000_000L, false)),
                        null, null, null, null));

        int jumlahPenjualan = 0;
        int jumlahSesi = 0;
        for (SesiDef def : sesiDefs) {
            // PLAN §3.6: nomor sesi demo #08-#12 (bukan #1-#5) agar tampilan sama dengan foto.
            jumlahSesi++;
            com.sikasir.stok.model.SesiKasir sesi = new com.sikasir.stok.model.SesiKasir();
            sesi.setDibukaOlehUserId(2L);
            sesi.setMulai(def.tanggal() + " 08:00:00");
            sesi.setModalAwal(def.modal());
            long sesiId = sesiDao.bukaDenganId(7L + jumlahSesi, sesi);

            // penjualan dalam sesi
            long tunaiMasuk = 0;
            for (PenjualanDef pd : def.penjualan()) {
                long trxId = buatPenjualan(penjualanDao, produkDao, produkIds, sesiId, pd);
                jumlahPenjualan++;
                if (pd.diVoid()) {
                    // void langsung: stok kembali + audit, transaksi tidak dihitung ke tunai
                    kembalikanStok(produkDao, pd.item(), produkIds);
                    penjualanDao.setVoid(trxId, 1L, "Salah input jumlah barang", pd.waktu());
                    catatVoid(auditLogDao, trxId, totalPenjualan(k, trxId), pd.waktu(), pd.item().size());
                } else {
                    tunaiMasuk += totalPenjualan(k, trxId);
                }
            }
            if (def.pengeluaran() != null) {
                sesiDao.tambahPengeluaran(sesiId, def.pengeluaran(), def.catatanPengeluaran());
            }
            if (def.selisih() != null) {
                // sesi ditutup: hitung fisik dari rumus; selisih sesuai foto
                long saldo = def.modal() + tunaiMasuk - (def.pengeluaran() == null ? 0 : def.pengeluaran());
                long fisik = saldo + def.selisih();
                sesiDao.tutup(sesiId, fisik, def.selisih(), def.catatanSelisih(), 2L, def.tanggal() + " 21:00:00");
            }
        }

        // ---------- Opname Roma: 24 → 19, kerugian Rp 34.000 (foto L06) ----------
        long romaId = produkIds.get("Roma Malkist Crackers 135g");
        produkDao.setStok(romaId, 24);
        AuditLog opname = new AuditLog();
        opname.setWaktu("2026-12-01 18:40:00");
        opname.setUserId(1L);
        opname.setAksi("STOCK_OPNAME");
        opname.setEntitas("produk");
        opname.setEntitasId(romaId);
        opname.setDetail("{\"nama\":\"Roma Malkist Crackers 135g\",\"stok_sistem\":24,\"stok_fisik\":19,"
                + "\"selisih_pcs\":-5,\"hpp_sen_saat_opname\":680000,\"nilai_kerugian_sen\":3400000}");
        auditLogDao.insert(opname);
        produkDao.setStok(romaId, 19);

        // ---------- Audit BACKUP (foto L10) ----------
        AuditLog backup = new AuditLog();
        backup.setWaktu("2026-12-01 20:00:00");
        backup.setUserId(1L);
        backup.setAksi("BACKUP");
        backup.setEntitas("database");
        backup.setDetail("{\"file\":\"backup/sikasir-20261201.db\"}");
        auditLogDao.insert(backup);

        return new HasilSeed(kategori.length, sup.size(), daftarProduk.size(),
                notaList.size(), jumlahPenjualan, jumlahSesi);
    }

    private void buatNota(Connection k, PembelianDao pembelianDao, ProdukDao produkDao,
                          Map<String, Long> produkIds, long supplierId, long userId,
                          String tanggal, String nomor, List<BarisBeli> baris) {
        long total = 0;
        List<PembelianDetail> detail = new ArrayList<>();
        for (BarisBeli b : baris) {
            long produkId = produkIds.get(b.produk());
            Produk p = produkDao.cariId(produkId).orElseThrow();
            PembelianDetail d = new PembelianDetail();
            d.setProdukId(produkId);
            d.setSatuan(b.satuan());
            if ("DUS".equals(b.satuan())) {
                int rasio = p.getRasioKonversi();
                d.setQtyDus(b.qty());
                d.setRasioTerpakai(rasio);
                d.setQtyPcs(b.qty() * rasio);
                d.setHargaBeliPerDus(b.harga());
                d.setHargaBeliPerPcs(FormatUang.bagiSen(b.harga(), rasio));
            } else {
                d.setQtyPcs(b.qty());
                d.setHargaBeliPerPcs(b.harga());
            }
            long subtotal = (long) b.qty() * b.harga();
            d.setDiskon(0);
            d.setSubtotal(subtotal);
            total += subtotal;
            detail.add(d);
        }

        Pembelian nota = new Pembelian();
        nota.setSupplierId(supplierId);
        nota.setUserId(userId);
        nota.setTanggal(tanggal);
        nota.setNomorNota(nomor);
        nota.setMetodeBayar("TUNAI");
        nota.setTotalBayar(total);
        long notaId = pembelianDao.insert(nota);

        for (int i = 0; i < detail.size(); i++) {
            PembelianDetail d = detail.get(i);
            d.setPembelianId(notaId);
            pembelianDao.insertDetail(d);
            // stok & HPP bergerak seperti pada PembelianService (moving average)
            Produk kini = produkDao.cariId(d.getProdukId()).orElseThrow();
            long nilaiLama = (long) kini.getStokPcs() * kini.getHppTerkini();
            long stokBaru = (long) kini.getStokPcs() + d.getQtyPcs();
            long hppBaru = FormatUang.bagiSen(nilaiLama + (long) d.getQtyPcs() * d.getHargaBeliPerPcs(), stokBaru);
            produkDao.tambahStok(d.getProdukId(), d.getQtyPcs());
            produkDao.updateHpp(d.getProdukId(), hppBaru);
        }
    }

    private long buatPenjualan(PenjualanDao penjualanDao, ProdukDao produkDao, Map<String, Long> produkIds,
                               long sesiId, PenjualanDef def) {
        long total = 0;
        record Baris(long produkId, String nama, int qty, long harga, long hpp) {
        }
        List<Baris> baris = new ArrayList<>();
        for (ItemJual item : def.item()) {
            long produkId = produkIds.get(item.produk());
            Produk p = produkDao.cariId(produkId).orElseThrow();
            long subtotal = (long) item.qty() * p.getHargaJual();
            total += subtotal;
            baris.add(new Baris(produkId, p.getNama(), item.qty(), p.getHargaJual(), p.getHppTerkini()));
        }

        Penjualan nota = new Penjualan();
        nota.setUserId(2L);
        nota.setSesiId(sesiId);
        nota.setWaktu(def.waktu());
        nota.setTotal(total);
        nota.setBayarTunai(def.tunai());
        nota.setKembalian(def.tunai() - total);
        nota.setMetodeBayar("TUNAI");
        nota.setStatus("LUNAS");
        long id = penjualanDao.insert(nota);

        for (Baris b : baris) {
            PenjualanDetail d = new PenjualanDetail();
            d.setPenjualanId(id);
            d.setProdukId(b.produkId());
            d.setNamaProdukSnapshot(b.nama());
            d.setQtyPcs(b.qty());
            d.setHargaJualSatuan(b.harga());
            d.setSubtotal((long) b.qty() * b.harga());
            d.setHppSatuanSnapshot(b.hpp());
            penjualanDao.insertDetail(d);
            if (!produkDao.kurangiStok(b.produkId(), b.qty())) {
                throw new IllegalStateException("Stok tidak cukup saat seeding untuk produk " + b.nama());
            }
        }
        return id;
    }

    private void kembalikanStok(ProdukDao produkDao, List<ItemJual> items, Map<String, Long> produkIds) {
        for (ItemJual item : items) {
            produkDao.tambahStok(produkIds.get(item.produk()), item.qty());
        }
    }

    private long totalPenjualan(Connection k, long penjualanId) {
        // total sudah diketahui dari isi nota; baca ulang dari DB agar sumber tunggal
        return new PenjualanDao(k).cariId(penjualanId).orElseThrow().getTotal();
    }

    private void catatVoid(AuditLogDao auditLogDao, long penjualanId, long totalSen, String waktu, int jumlahItem) {
        AuditLog log = new AuditLog();
        log.setWaktu(waktu);
        log.setUserId(1L);
        log.setAksi("VOID_PENJUALAN");
        log.setEntitas("penjualan");
        log.setEntitasId(penjualanId);
        log.setDetail("{\"total\":" + totalSen + ",\"alasan\":\"Salah input jumlah barang\","
                + "\"lintas_sesi\":false,\"jumlah_item\":" + jumlahItem + "}");
        auditLogDao.insert(log);
    }
}
