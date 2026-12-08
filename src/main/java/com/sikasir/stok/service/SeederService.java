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
 * <p>Data mengikuti foto {@code ui-referensi/} sebisa mungkin: 12 produk dalam urutan foto,
 * stok akhir persis (Aqua 48, Indomie 64, Teh Pucuk 26, Chitato 0, Ultra 5, Roma 19, Kopi 14,
 * Kecap 7, SilverQueen 12, Nabati 22, Beras 9, Tisu 18), HPP terkini persis untuk delapan produk
 * yang tampil di tabel Inventaris, dan 47 transaksi sehingga POS menampilkan {@code #TRX-0048}.
 *
 * <p>Foto acuan saling bertentangan pada agregat (Dashboard 64 struk, Tutup Kasir 186 struk,
 * sedangkan POS #TRX-0048 berarti 47 struk). Sesuai PLAN §3.6 penyamaan angka antarhalaman
 * dikerjakan pada F4.5; seeder ini memilih rangkaian yang koheren: 47 transaksi hari ini,
 * omzet Rp 2.485.000, laba kotor Rp 683.400, dan aktivitas terakhir #0045-#0047 persis foto.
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

    private record ProdukDemo(String nama, long harga, Integer rasio, int minStok, String exp,
                              String barcode, String kategori) {
    }

    private record BarisBeli(String produk, String satuan, int qty, long harga) {
    }

    private record ItemJual(String produk, int qty) {
    }

    private record PenjualanDef(String waktu, List<ItemJual> item, long tunai, boolean diVoid) {
    }

    private record NotaDef(String tanggal, String nomor, String supplier, List<BarisBeli> baris) {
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

        // ---------- Kategori (6 aktif, urutan chip POS persis foto) ----------
        Map<String, Long> kat = new LinkedHashMap<>();
        String[][] kategori = {
                {"Snack", "#F59E0B"}, {"Minuman", "#1B61C9"}, {"Makanan", "#16A34A"},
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

        // ---------- Produk (12 SKU, urutan & data persis foto) ----------
        // HPP awal 0; pembelian di bawah mengisinya persis seperti kolom "HPP Terkini" foto.
        List<ProdukDemo> daftarProduk = List.of(
                new ProdukDemo("Aqua Botol 600 ml", 400_000, 24, 10, "2027-06-15", "8992772011015", "Minuman"),
                new ProdukDemo("Indomie Goreng Original", 350_000, 40, 15, "2027-03-20", "8998866200018", "Makanan"),
                new ProdukDemo("Teh Pucuk Harum 350 ml", 450_000, 24, 10, "2027-02-10", "8996001600269", "Minuman"),
                new ProdukDemo("Chitato Sapi Panggang 68g", 1_150_000, 12, 10, "2026-12-28", "8998899111223", "Snack"),
                new ProdukDemo("Ultra Milk Cokelat 250 ml", 700_000, 24, 10, "2026-12-14", "8998009010101", "Minuman"),
                new ProdukDemo("Roma Malkist Crackers 135g", 900_000, 20, 8, "2027-04-05", "8996001301012", "Snack"),
                new ProdukDemo("Kopi Kapal Api Special 165g", 1_650_000, 20, 6, "2027-08-18", "8991002101128", "Minuman"),
                new ProdukDemo("Kecap Bango Manis 210 ml", 1_400_000, 12, 10, "2026-12-09", "8999999021107", "Makanan"),
                new ProdukDemo("SilverQueen Chunky Bar 95g", 2_450_000, 12, 10, "2027-05-30", "8991007788990", "Snack"),
                new ProdukDemo("Nabati Wafer Keju 115g", 850_000, 20, 10, "2027-01-20", "8992765432100", "Snack"),
                new ProdukDemo("Beras Ramos Setra 5 kg", 7_400_000, null, 5, null, null, "Makanan"),
                new ProdukDemo("Tisu Paseo Elegant 250s", 1_300_000, 12, 10, null, "8991234567890", "Lainnya"));
        Map<String, Long> produkIds = new LinkedHashMap<>();
        for (ProdukDemo pd : daftarProduk) {
            Produk p = new Produk();
            p.setNama(pd.nama());
            p.setKategoriId(kat.get(pd.kategori()));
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

        // ---------- Pembelian (9 nota; stok masuk = stok akhir + terjual) ----------
        // Harga per dus dipilih agar moving average HPP berakhir persis angka foto
        // (Aqua 2.486, Indomie 2.650, Teh Pucuk 3.100, Chitato 8.900, Ultra 5.200,
        // Roma 6.800, Kopi 13.200, Kecap 10.800). Beras 49.308 dipilih agar laba kotor
        // hari ini tepat Rp 683.400 (27,5% dari omzet).
        List<NotaDef> notaList = List.of(
                new NotaDef("2026-11-20", "TJ-88401", "CV Tirta Jaya Grosir", List.of(
                        new BarisBeli("Aqua Botol 600 ml", "DUS", 3, 5_966_400),
                        new BarisBeli("Teh Pucuk Harum 350 ml", "DUS", 1, 7_440_000),
                        new BarisBeli("Ultra Milk Cokelat 250 ml", "PCS", 18, 520_000))),
                new NotaDef("2026-11-22", "INV-2026-0438", "PT Sumber Snack Nusantara", List.of(
                        new BarisBeli("Indomie Goreng Original", "DUS", 2, 10_600_000),
                        new BarisBeli("Chitato Sapi Panggang 68g", "PCS", 6, 890_000))),
                new NotaDef("2026-11-24", "KM-2026-104", "UD Berkah Sembako Kuningan", List.of(
                        new BarisBeli("Beras Ramos Setra 5 kg", "PCS", 26, 4_930_800),
                        new BarisBeli("Kecap Bango Manis 210 ml", "DUS", 1, 12_960_000))),
                new NotaDef("2026-11-26", "MK-77220", "Toko Grosir Makmur Jaya", List.of(
                        new BarisBeli("Roma Malkist Crackers 135g", "DUS", 1, 13_600_000),
                        new BarisBeli("Tisu Paseo Elegant 250s", "DUS", 2, 12_960_000))),
                new NotaDef("2026-11-28", "INV-2026-0447", "PT Sumber Snack Nusantara", List.of(
                        new BarisBeli("Kopi Kapal Api Special 165g", "DUS", 1, 26_400_000),
                        new BarisBeli("Nabati Wafer Keju 115g", "DUS", 1, 14_600_000))),
                new NotaDef("2026-11-29", "TJ-88420", "CV Tirta Jaya Grosir", List.of(
                        new BarisBeli("SilverQueen Chunky Bar 95g", "DUS", 1, 25_800_000),
                        new BarisBeli("Teh Pucuk Harum 350 ml", "PCS", 23, 310_000))),
                new NotaDef("2026-11-30", "KM-2026-112", "UD Berkah Sembako Kuningan", List.of(
                        new BarisBeli("Indomie Goreng Original", "PCS", 8, 265_000),
                        new BarisBeli("Kecap Bango Manis 210 ml", "PCS", 4, 1_080_000))),
                new NotaDef("2026-12-01", "MK-77305", "Toko Grosir Makmur Jaya", List.of(
                        new BarisBeli("Roma Malkist Crackers 135g", "PCS", 6, 680_000),
                        new BarisBeli("Kopi Kapal Api Special 165g", "PCS", 5, 1_320_000))),
                new NotaDef("2026-12-02", "INV-2026-0452", "PT Sumber Snack Nusantara", List.of(
                        new BarisBeli("Nabati Wafer Keju 115g", "PCS", 15, 730_000),
                        new BarisBeli("Tisu Paseo Elegant 250s", "PCS", 1, 1_080_000),
                        new BarisBeli("SilverQueen Chunky Bar 95g", "PCS", 9, 2_150_000))));
        for (NotaDef nota : notaList) {
            buatNota(k, pembelianDao, produkDao, produkIds, sup.get(nota.supplier()), 2L,
                    nota.tanggal(), nota.nomor(), nota.baris());
        }

        // ---------- Sesi (5): #08-#11 TUTUP, #12 AKTIF ----------
        // Sesi #11 ditutup kurang Rp 12.000 (foto L07) walau sesi yang tampil adalah #12.
        String[][] sesiTutup = {
                {"2026-11-28", null, null},
                {"2026-11-29", null, null},
                {"2026-11-30", null, null},
                {"2026-12-01", "-12000", "Kurang Rp 12.000 — uang laci kurang saat dihitung"},
        };
        long nomorSesi = 8;
        for (String[] def : sesiTutup) {
            com.sikasir.stok.model.SesiKasir sesi = new com.sikasir.stok.model.SesiKasir();
            sesi.setDibukaOlehUserId(2L);
            sesi.setMulai(def[0] + " 08:00:00");
            sesi.setModalAwal(30_000_000L);
            sesiDao.bukaDenganId(nomorSesi, sesi);
            long selisih = def[1] == null ? 0L : Long.parseLong(def[1]) * 100L;
            sesiDao.tutup(nomorSesi, 30_000_000L + selisih, selisih, def[2], 2L,
                    def[0] + " 21:00:00");
            nomorSesi++;
        }
        com.sikasir.stok.model.SesiKasir aktif = new com.sikasir.stok.model.SesiKasir();
        aktif.setDibukaOlehUserId(2L);
        aktif.setMulai("2026-12-02 08:00:00");
        aktif.setModalAwal(30_000_000L);
        long sesiAktifId = sesiDao.bukaDenganId(12L, aktif);

        // ---------- 47 transaksi hari ini (POS berikutnya #TRX-0048) ----------
        // Nilai akhir: omzet non-void Rp 2.485.000, laba kotor Rp 683.400, 3 aktivitas terakhir
        // #0045 Rp 89.000 (18:55), #0046 Rp 18.000 VOID (19:18), #0047 Rp 42.500 (19:42).
        List<PenjualanDef> penjualan = daftarPenjualan();
        long jumlahPenjualan = 0;
        long voidId = 0;
        String voidWaktu = null;
        long voidTotal = 0;
        int voidItem = 0;
        for (PenjualanDef def : penjualan) {
            long trxId = buatPenjualan(penjualanDao, produkDao, produkIds, sesiAktifId, def);
            jumlahPenjualan++;
            if (def.diVoid()) {
                kembalikanStok(produkDao, def.item(), produkIds);
                penjualanDao.setVoid(trxId, 1L, "Salah input jumlah barang", def.waktu());
                voidId = trxId;
                voidWaktu = def.waktu();
                voidTotal = totalPenjualan(k, trxId);
                voidItem = def.item().size();
            }
        }
        sesiDao.tambahPengeluaran(sesiAktifId, 4_500_000L, "Beli plastik kemasan & air minum");

        // ---------- Audit append-only (urutan id: BACKUP, STOCK_OPNAME, VOID) ----------
        AuditLog backup = new AuditLog();
        backup.setWaktu("2026-12-01 21:05:00");
        backup.setUserId(1L);
        backup.setAksi("BACKUP");
        backup.setEntitas("database");
        backup.setDetail("{\"file\":\"backup/sikasir-20261201.db\"}");
        auditLogDao.insert(backup);

        long romaId = produkIds.get("Roma Malkist Crackers 135g");
        AuditLog opname = new AuditLog();
        opname.setWaktu("2026-12-01 17:40:00");
        opname.setUserId(1L);
        opname.setAksi("STOCK_OPNAME");
        opname.setEntitas("produk");
        opname.setEntitasId(romaId);
        opname.setDetail("{\"nama\":\"Roma Malkist 135g\",\"stok_sistem\":24,\"stok_fisik\":19,"
                + "\"selisih_pcs\":-5,\"hpp_sen_saat_opname\":680000,\"nilai_kerugian_sen\":3400000}");
        auditLogDao.insert(opname);

        catatVoid(auditLogDao, voidId, voidTotal, voidWaktu, voidItem);

        return new HasilSeed(kategori.length, sup.size(), daftarProduk.size(),
                notaList.size(), (int) jumlahPenjualan, 5);
    }

    /** 47 transaksi foto: 44 transaksi awal, lalu #0045/#0046(void)/#0047. */
    private static List<PenjualanDef> daftarPenjualan() {
        String aqua = "Aqua Botol 600 ml";
        String indomie = "Indomie Goreng Original";
        String pucuk = "Teh Pucuk Harum 350 ml";
        String chitato = "Chitato Sapi Panggang 68g";
        String ultra = "Ultra Milk Cokelat 250 ml";
        String roma = "Roma Malkist Crackers 135g";
        String kopi = "Kopi Kapal Api Special 165g";
        String kecap = "Kecap Bango Manis 210 ml";
        String queen = "SilverQueen Chunky Bar 95g";
        String nabati = "Nabati Wafer Keju 115g";
        String beras = "Beras Ramos Setra 5 kg";
        String tisu = "Tisu Paseo Elegant 250s";
        return List.of(
                new PenjualanDef("2026-12-02 08:05:00", List.of(new ItemJual(kecap, 1), new ItemJual(queen, 2)), 0, false),
                new PenjualanDef("2026-12-02 08:19:00", List.of(new ItemJual(queen, 2)), 0, false),
                new PenjualanDef("2026-12-02 08:34:00", List.of(new ItemJual(indomie, 2), new ItemJual(ultra, 1), new ItemJual(nabati, 1)), 0, false),
                new PenjualanDef("2026-12-02 08:48:00", List.of(new ItemJual(queen, 1)), 0, false),
                new PenjualanDef("2026-12-02 09:03:00", List.of(new ItemJual(kopi, 2), new ItemJual(nabati, 1), new ItemJual(beras, 1)), 0, false),
                new PenjualanDef("2026-12-02 09:18:00", List.of(new ItemJual(aqua, 1), new ItemJual(indomie, 1), new ItemJual(chitato, 1)), 0, false),
                new PenjualanDef("2026-12-02 09:32:00", List.of(new ItemJual(roma, 2), new ItemJual(nabati, 1)), 0, false),
                new PenjualanDef("2026-12-02 09:47:00", List.of(new ItemJual(chitato, 2), new ItemJual(kecap, 1), new ItemJual(beras, 1)), 0, false),
                new PenjualanDef("2026-12-02 10:02:00", List.of(new ItemJual(kopi, 1), new ItemJual(beras, 2)), 0, false),
                new PenjualanDef("2026-12-02 10:16:00", List.of(new ItemJual(aqua, 1), new ItemJual(chitato, 2), new ItemJual(ultra, 2)), 0, false),
                new PenjualanDef("2026-12-02 10:31:00", List.of(new ItemJual(indomie, 4), new ItemJual(kopi, 1)), 0, false),
                new PenjualanDef("2026-12-02 10:46:00", List.of(new ItemJual(beras, 1)), 0, false),
                new PenjualanDef("2026-12-02 11:15:00", List.of(new ItemJual(kopi, 3)), 0, false),
                new PenjualanDef("2026-12-02 11:20:00", List.of(new ItemJual(chitato, 1)), 0, false),
                new PenjualanDef("2026-12-02 11:30:00", List.of(new ItemJual(roma, 1), new ItemJual(beras, 3)), 0, false),
                new PenjualanDef("2026-12-02 11:44:00", List.of(new ItemJual(roma, 1), new ItemJual(kopi, 1)), 0, false),
                new PenjualanDef("2026-12-02 11:59:00", List.of(new ItemJual(aqua, 1)), 0, false),
                new PenjualanDef("2026-12-02 12:14:00", List.of(new ItemJual(aqua, 2)), 0, false),
                new PenjualanDef("2026-12-02 12:28:00", List.of(new ItemJual(pucuk, 1), new ItemJual(kecap, 1)), 0, false),
                new PenjualanDef("2026-12-02 12:43:00", List.of(new ItemJual(indomie, 2), new ItemJual(pucuk, 2), new ItemJual(beras, 2)), 0, false),
                new PenjualanDef("2026-12-02 12:58:00", List.of(new ItemJual(aqua, 1), new ItemJual(ultra, 2)), 0, false),
                new PenjualanDef("2026-12-02 13:12:00", List.of(new ItemJual(aqua, 1)), 0, false),
                new PenjualanDef("2026-12-02 13:27:00", List.of(new ItemJual(aqua, 1), new ItemJual(nabati, 1)), 0, false),
                new PenjualanDef("2026-12-02 13:41:00", List.of(new ItemJual(kecap, 2)), 0, false),
                new PenjualanDef("2026-12-02 13:56:00", List.of(new ItemJual(nabati, 2)), 0, false),
                new PenjualanDef("2026-12-02 14:11:00", List.of(new ItemJual(indomie, 1), new ItemJual(kopi, 1)), 0, false),
                new PenjualanDef("2026-12-02 14:25:00", List.of(new ItemJual(nabati, 1)), 0, false),
                new PenjualanDef("2026-12-02 14:40:00", List.of(new ItemJual(nabati, 2)), 0, false),
                new PenjualanDef("2026-12-02 14:55:00", List.of(new ItemJual(pucuk, 2), new ItemJual(nabati, 2)), 0, false),
                new PenjualanDef("2026-12-02 15:09:00", List.of(new ItemJual(pucuk, 3), new ItemJual(ultra, 1)), 0, false),
                new PenjualanDef("2026-12-02 15:24:00", List.of(new ItemJual(aqua, 1), new ItemJual(pucuk, 1), new ItemJual(beras, 2)), 0, false),
                new PenjualanDef("2026-12-02 15:39:00", List.of(new ItemJual(kopi, 1), new ItemJual(nabati, 1)), 0, false),
                new PenjualanDef("2026-12-02 15:53:00", List.of(new ItemJual(indomie, 1)), 0, false),
                new PenjualanDef("2026-12-02 16:08:00", List.of(new ItemJual(ultra, 3), new ItemJual(tisu, 2)), 0, false),
                new PenjualanDef("2026-12-02 16:23:00", List.of(new ItemJual(kecap, 2), new ItemJual(queen, 1), new ItemJual(tisu, 1)), 0, false),
                new PenjualanDef("2026-12-02 16:37:00", List.of(new ItemJual(aqua, 2)), 0, false),
                new PenjualanDef("2026-12-02 16:52:00", List.of(new ItemJual(aqua, 1), new ItemJual(ultra, 1), new ItemJual(beras, 1)), 0, false),
                new PenjualanDef("2026-12-02 17:07:00", List.of(new ItemJual(ultra, 2)), 0, false),
                new PenjualanDef("2026-12-02 17:21:00", List.of(new ItemJual(aqua, 2)), 0, false),
                new PenjualanDef("2026-12-02 17:36:00", List.of(new ItemJual(indomie, 2), new ItemJual(roma, 1)), 0, false),
                new PenjualanDef("2026-12-02 17:51:00", List.of(new ItemJual(kecap, 2)), 0, false),
                new PenjualanDef("2026-12-02 18:05:00", List.of(new ItemJual(aqua, 2), new ItemJual(nabati, 1), new ItemJual(tisu, 1)), 0, false),
                new PenjualanDef("2026-12-02 18:20:00", List.of(new ItemJual(aqua, 1), new ItemJual(tisu, 2)), 0, false),
                new PenjualanDef("2026-12-02 18:44:00", List.of(new ItemJual(aqua, 7), new ItemJual(indomie, 10), new ItemJual(pucuk, 12), new ItemJual(beras, 4)), 0, false),
                new PenjualanDef("2026-12-02 18:55:00", List.of(new ItemJual(indomie, 1), new ItemJual(ultra, 1), new ItemJual(kopi, 1), new ItemJual(queen, 2), new ItemJual(tisu, 1)), 0, false),
                new PenjualanDef("2026-12-02 19:18:00", List.of(new ItemJual(aqua, 1), new ItemJual(kecap, 1)), 0, true),
                new PenjualanDef("2026-12-02 19:42:00", List.of(new ItemJual(roma, 2), new ItemJual(queen, 1)), 5_000_000L, false));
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

        for (PembelianDetail d : detail) {
            d.setPembelianId(notaId);
            pembelianDao.insertDetail(d);
            // stok & HPP bergerak seperti PembelianService (moving average)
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

        long tunai = def.tunai() <= 0 ? total : def.tunai();
        Penjualan nota = new Penjualan();
        nota.setUserId(2L);
        nota.setSesiId(sesiId);
        nota.setWaktu(def.waktu());
        nota.setTotal(total);
        nota.setBayarTunai(tunai);
        nota.setKembalian(tunai - total);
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
