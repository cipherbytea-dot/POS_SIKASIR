package com.sikasir.stok.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Locale;
import java.util.List;
import java.util.function.Supplier;

import com.sikasir.stok.dao.PembelianDao;
import com.sikasir.stok.dao.ProdukDao;
import com.sikasir.stok.dao.SupplierDao;
import com.sikasir.stok.dao.UserDao;
import com.sikasir.stok.db.DbException;
import com.sikasir.stok.db.Koneksi;
import com.sikasir.stok.db.Tx;
import com.sikasir.stok.model.Pembelian;
import com.sikasir.stok.model.PembelianDetail;
import com.sikasir.stok.model.Produk;
import com.sikasir.stok.util.FormatUang;
import com.sikasir.stok.util.TanggalWaktu;

/**
 * Mencatat nota pembelian (kulakan) grosir secara atomik.
 *
 * <p>Alur (PLAN F2.3, §3.3, §3.4):
 * <ol>
 *   <li>Validasi header + tiap baris (supplier/produk aktif, qty ≥ 1, diskon ≤ subtotal).</li>
 *   <li>DUS → qty_pcs = qty × rasio (snapshot {@code rasio_terpakai} ke baris);
 *       harga per pcs = {@code FormatUang.bagiSen(hargaDus, rasio)} (rupiah HALF_UP, ×100 ke sen).</li>
 *   <li>Insert nota + detail, lalu stok bertambah dan HPP bergerak (moving average)
 *       per baris — baris ganda produk yang sama diproses berurutan.</li>
 *   <li>Semua dalam satu transaksi ({@link Tx}); gagal di tengah = rollback total.</li>
 * </ol>
 *
 * <p>Service ini membuka koneksi sendiri lewat {@code bukaKoneksi} (produksi: {@link Koneksi#buka()});
 * pengujian menyuntik koneksi ke berkas SQLite sementara.
 */
public class PembelianService {

    private final Supplier<Connection> bukaKoneksi;

    public PembelianService() {
        this(Koneksi::buka);
    }

    /** Konstruktor paket-privat untuk pengujian (koneksi ke database uji). */
    PembelianService(Supplier<Connection> bukaKoneksi) {
        this.bukaKoneksi = bukaKoneksi;
    }

    /** Baris nota dari layar Pembelian. {@code hargaSatuan} = per DUS (satuan DUS) atau per pcs (satuan PCS). */
    public record BarisNota(long produkId, String satuan, int qty, long hargaSatuan, long diskon) {
    }

    /** Permintaan penyimpanan nota; {@code tanggal} kosong = hari ini; {@code metodeBayar} kosong = TUNAI. */
    public record PermintaanNota(long supplierId, long userId, String tanggal, String nomorNota,
                                 String metodeBayar, String catatan, List<BarisNota> baris) {
    }

    /** Hasil penyimpanan; {@code totalBayar} dalam sen. */
    public record HasilNota(long pembelianId, long totalBayar) {
    }

    /** Hasil hitung internal per baris (sebelum menyentuh DB). */
    private record BarisTerhitung(long produkId, String satuan, int qty, Integer qtyDus, Integer rasioTerpakai,
                                  int qtyPcs, Long hargaBeliPerDus, long hargaBeliPerPcs,
                                  long diskon, long subtotal, String namaProduk) {
    }

    public HasilNota catat(PermintaanNota req) {
        try (Connection koneksi = bukaKoneksi.get()) {
            return Tx.jalan(koneksi, k -> proses(req, k));
        } catch (SQLException e) {
            throw new DbException("Gagal membuka/menutup koneksi transaksi pembelian", e);
        }
    }

    private HasilNota proses(PermintaanNota req, Connection k) {
        if (req == null || req.baris() == null || req.baris().isEmpty()) {
            throw new ServiceException("Nota pembelian tidak boleh kosong.");
        }
        String nomorNota = wajar(req.nomorNota());
        if (nomorNota == null) {
            throw new ServiceException("Nomor nota wajib diisi.");
        }
        String tanggal = tanggalNota(req.tanggal());
        String mm = wajar(req.metodeBayar());
        String metodeBayar = mm == null ? "TUNAI" : mm.toUpperCase(Locale.ROOT);

        UserDao userDao = new UserDao(k);
        SupplierDao supplierDao = new SupplierDao(k);
        ProdukDao produkDao = new ProdukDao(k);
        PembelianDao pembelianDao = new PembelianDao(k);

        if (userDao.cariId(req.userId()).filter(u -> u.isAktif()).isEmpty()) {
            throw new ServiceException("Pengguna pencatat tidak ditemukan atau nonaktif.");
        }
        var supplier = supplierDao.cariId(req.supplierId())
                .orElseThrow(() -> new ServiceException("Supplier tidak ditemukan."));
        if (!supplier.isAktif()) {
            throw new ServiceException("Supplier '" + supplier.getNama() + "' sedang nonaktif.");
        }

        List<BarisTerhitung> barisTerhitung = new ArrayList<>();
        long total = 0;
        int nomor = 0;
        for (BarisNota baris : req.baris()) {
            nomor++;
            BarisTerhitung b = hitungBaris(produkDao, baris, nomor);
            barisTerhitung.add(b);
            total += b.subtotal();
        }

        Pembelian nota = new Pembelian();
        nota.setSupplierId(req.supplierId());
        nota.setUserId(req.userId());
        nota.setTanggal(tanggal);
        nota.setNomorNota(nomorNota);
        nota.setMetodeBayar(metodeBayar);
        nota.setTotalBayar(total);
        nota.setCatatan(wajar(req.catatan()));
        long pembelianId = pembelianDao.insert(nota);

        for (BarisTerhitung b : barisTerhitung) {
            PembelianDetail d = new PembelianDetail();
            d.setPembelianId(pembelianId);
            d.setProdukId(b.produkId());
            d.setSatuan(b.satuan());
            d.setQtyDus(b.qtyDus());
            d.setRasioTerpakai(b.rasioTerpakai());
            d.setQtyPcs(b.qtyPcs());
            d.setHargaBeliPerDus(b.hargaBeliPerDus());
            d.setHargaBeliPerPcs(b.hargaBeliPerPcs());
            d.setDiskon(b.diskon());
            d.setSubtotal(b.subtotal());
            pembelianDao.insertDetail(d);
            terapkanStokDanHpp(produkDao, b);
        }
        return new HasilNota(pembelianId, total);
    }

    private BarisTerhitung hitungBaris(ProdukDao produkDao, BarisNota baris, int nomor) {
        Produk p = produkDao.cariId(baris.produkId())
                .orElseThrow(() -> new ServiceException("Baris " + nomor + ": produk tidak ditemukan."));
        if (!p.isAktif()) {
            throw new ServiceException("Baris " + nomor + ": produk '" + p.getNama() + "' sedang nonaktif.");
        }
        String satuan = baris.satuan() == null ? "" : baris.satuan().trim().toUpperCase(Locale.ROOT);
        if (!satuan.equals("DUS") && !satuan.equals("PCS")) {
            throw new ServiceException("Baris " + nomor + ": satuan harus DUS atau PCS.");
        }
        if (baris.qty() < 1) {
            throw new ServiceException("Baris " + nomor + ": jumlah minimal 1.");
        }
        if (baris.hargaSatuan() < 0) {
            throw new ServiceException("Baris " + nomor + ": harga beli tidak boleh negatif.");
        }
        if (baris.diskon() < 0) {
            throw new ServiceException("Baris " + nomor + ": diskon tidak boleh negatif.");
        }

        if (satuan.equals("DUS")) {
            Integer rasio = p.getRasioKonversi();
            if (rasio == null || rasio < 1) {
                throw new ServiceException("Baris " + nomor + ": produk '" + p.getNama()
                        + "' belum punya rasio dus (pcs per dus) — isi rasio di Master Data lebih dulu.");
            }
            long qtyPcsLong = (long) baris.qty() * rasio;
            if (qtyPcsLong > Integer.MAX_VALUE) {
                throw new ServiceException("Baris " + nomor + ": jumlah pcs melebihi batas maksimum.");
            }
            long subtotal = (long) baris.qty() * baris.hargaSatuan() - baris.diskon();
            if (subtotal < 0) {
                throw new ServiceException("Baris " + nomor + ": diskon melebihi subtotal.");
            }
            // Harga per pcs: sen -> rupiah (HALF_UP, 2 desimal) -> sen
            long hargaPcs = FormatUang.bagiSen(baris.hargaSatuan(), rasio);
            return new BarisTerhitung(p.getId(), satuan, baris.qty(), baris.qty(), rasio,
                    (int) qtyPcsLong, baris.hargaSatuan(), hargaPcs, baris.diskon(), subtotal, p.getNama());
        }

        long subtotal = (long) baris.qty() * baris.hargaSatuan() - baris.diskon();
        if (subtotal < 0) {
            throw new ServiceException("Baris " + nomor + ": diskon melebihi subtotal.");
        }
        return new BarisTerhitung(p.getId(), satuan, baris.qty(), null, null,
                baris.qty(), null, baris.hargaSatuan(), baris.diskon(), subtotal, p.getNama());
    }

    private void terapkanStokDanHpp(ProdukDao produkDao, BarisTerhitung b) {
        // Baca ulang dari DB agar baris ganda produk yang sama dalam satu nota
        // memproses stok & HPP secara berurutan dan konsisten.
        Produk kini = produkDao.cariId(b.produkId())
                .orElseThrow(() -> new ServiceException("Produk '" + b.namaProduk() + "' tidak ditemukan."));
        long stokLama = kini.getStokPcs();
        long nilaiStokLama = stokLama * kini.getHppTerkini();
        long stokBaru = stokLama + b.qtyPcs();
        long hppBaru = FormatUang.bagiSen(nilaiStokLama + (long) b.qtyPcs() * b.hargaBeliPerPcs(), stokBaru);
        produkDao.tambahStok(b.produkId(), b.qtyPcs());
        produkDao.updateHpp(b.produkId(), hppBaru);
    }

    private static String tanggalNota(String tanggal) {
        String bersih = wajar(tanggal);
        if (bersih == null) {
            return TanggalWaktu.hariIni();
        }
        try {
            LocalDate.parse(bersih, java.time.format.DateTimeFormatter.ISO_LOCAL_DATE);
            return bersih;
        } catch (DateTimeParseException e) {
            throw new ServiceException("Format tanggal harus YYYY-MM-DD.");
        }
    }

    private static String wajar(String teks) {
        if (teks == null) {
            return null;
        }
        String bersih = teks.trim();
        return bersih.isEmpty() ? null : bersih;
    }
}
