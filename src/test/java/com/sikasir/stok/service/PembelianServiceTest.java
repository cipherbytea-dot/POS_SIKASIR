package com.sikasir.stok.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import com.sikasir.stok.dao.PembelianDao;
import com.sikasir.stok.dao.ProdukDao;
import com.sikasir.stok.dao.SupplierDao;
import com.sikasir.stok.db.Koneksi;
import com.sikasir.stok.db.Skema;
import com.sikasir.stok.model.Pembelian;
import com.sikasir.stok.model.PembelianDetail;
import com.sikasir.stok.model.Produk;
import com.sikasir.stok.model.Supplier;
import com.sikasir.stok.util.TanggalWaktu;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PembelianServiceTest {

    @TempDir
    Path tempDir;

    private String url;
    private Connection conn;               // koneksi pemantau untuk asersi
    private PembelianService service;
    private ProdukDao produkDao;
    private SupplierDao supplierDao;
    private PembelianDao pembelianDao;
    private int kategoriCounter;
    private long kategoriId = -1;

    @BeforeEach
    void siapkan() throws SQLException {
        url = "jdbc:sqlite:" + tempDir.resolve("test-pembelian.db");
        try (Connection bootstrap = Koneksi.buka(url)) {
            Skema.inisialisasi(bootstrap);
        }
        conn = Koneksi.buka(url);
        service = new PembelianService(() -> Koneksi.buka(url));
        produkDao = new ProdukDao(conn);
        supplierDao = new SupplierDao(conn);
        pembelianDao = new PembelianDao(conn);
    }

    @AfterEach
    void bersihkan() throws SQLException {
        conn.close();
    }

    private long buatKategoriId() throws SQLException {
        if (kategoriId > 0) {
            return kategoriId;
        }
        kategoriCounter++;
        try (var ps = conn.prepareStatement("INSERT INTO kategori_produk (nama, urutan, aktif) VALUES (?, 1, 1)")) {
            ps.setString(1, "Minuman " + kategoriCounter);
            ps.executeUpdate();
        }
        try (var rs = conn.prepareStatement("SELECT id FROM kategori_produk ORDER BY id DESC LIMIT 1").executeQuery()) {
            rs.next();
            kategoriId = rs.getLong(1);
            return kategoriId;
        }
    }

    private long buatProduk(String nama, int stok, long hpp, Integer rasio, long hargaJual) throws SQLException {
        long kategoriId = buatKategoriId();
        Produk p = new Produk();
        p.setNama(nama);
        p.setKategoriId(kategoriId);
        p.setHargaJual(hargaJual);
        p.setStokPcs(stok);
        p.setRasioKonversi(rasio);
        p.setHppTerkini(hpp);
        p.setStokMinimum(10);
        p.setAktif(true);
        return produkDao.insert(p);
    }

    private long buatSupplier(String nama) {
        Supplier s = new Supplier();
        s.setNama(nama);
        s.setAktif(true);
        return supplierDao.insert(s);
    }

    private PembelianService.BarisNota dus(long produkId, int qtyDus, long hargaPerDus) {
        return new PembelianService.BarisNota(produkId, "DUS", qtyDus, hargaPerDus, 0);
    }

    private PembelianService.BarisNota pcs(long produkId, int qty, long hargaPerPcs) {
        return new PembelianService.BarisNota(produkId, "PCS", qty, hargaPerPcs, 0);
    }

    private PembelianService.PermintaanNota nota(long supplierId, List<PembelianService.BarisNota> baris) {
        return new PembelianService.PermintaanNota(supplierId, 1L, null, "INV-TEST-001", null, null, baris);
    }

    @Test
    @DisplayName("Patokan PLAN §3.3: HPP moving average 12 @ Rp 2.400 + 72 @ Rp 2.500 = 248.571 sen")
    void hppMovingAverage() throws SQLException {
        long produkId = buatProduk("Teh Test", 12, 240_000, null, 400_000); // stok 12 @ Rp 2.400
        long supplierId = buatSupplier("CV Test");

        PembelianService.HasilNota hasil = service.catat(nota(supplierId, List.of(pcs(produkId, 72, 250_000))));

        assertEquals(250_000 * 72, hasil.totalBayar());
        Produk sesudah = produkDao.cariId(produkId).orElseThrow();
        assertEquals(84, sesudah.getStokPcs());
        assertEquals(248_571, sesudah.getHppTerkini());
    }

    @Test
    @DisplayName("Patokan PLAN §3.3: Rp 95.000 ÷ 24 = 395.833 sen/pcs; subtotal baris DUS tetap 285.000 (28.500.000 sen)")
    void konversiDusKePcs() throws SQLException {
        long produkId = buatProduk("Aqua Test", 0, 0, 24, 400_000);
        long supplierId = buatSupplier("PT Grosir");

        PembelianService.HasilNota hasil = service.catat(nota(supplierId, List.of(dus(produkId, 3, 9_500_000))));

        assertEquals(28_500_000, hasil.totalBayar());
        List<PembelianDetail> detail = pembelianDao.detailUntuk(hasil.pembelianId());
        assertEquals(1, detail.size());
        PembelianDetail d = detail.get(0);
        assertEquals("DUS", d.getSatuan());
        assertEquals(Integer.valueOf(3), d.getQtyDus());
        assertEquals(Integer.valueOf(24), d.getRasioTerpakai());
        assertEquals(72, d.getQtyPcs());
        assertEquals(Long.valueOf(9_500_000), d.getHargaBeliPerDus());
        assertEquals(395_833, d.getHargaBeliPerPcs());
        assertEquals(28_500_000, d.getSubtotal());

        Produk sesudah = produkDao.cariId(produkId).orElseThrow();
        assertEquals(72, sesudah.getStokPcs());
        assertEquals(395_833, sesudah.getHppTerkini());
    }

    @Test
    @DisplayName("Nota gabungan DUS + PCS: total = jumlah subtotal tanpa pembulatan ulang")
    void gabunganDusDanPcs() throws SQLException {
        long dusId = buatProduk("Roma Test", 0, 0, 20, 900_000);
        long pcsId = buatProduk("Silverqueen Test", 5, 1_800_000, null, 2_450_000);
        long supplierId = buatSupplier("PT Grosir");

        PembelianService.HasilNota hasil = service.catat(nota(supplierId, List.of(
                dus(dusId, 2, 120_000_000),   // 2 x Rp 1.200.000 = Rp 2.400.000
                pcs(pcsId, 3, 150_000))));     // 3 x Rp 1.500     = Rp     4.500

        assertEquals(240_000_000 + 450_000, hasil.totalBayar());
    }

    @Test
    @DisplayName("Diskon mengurangi subtotal baris; diskon melebihi subtotal ditolak")
    void diskon() throws SQLException {
        long produkId = buatProduk("Chitato Test", 0, 0, 12, 1_150_000);
        long supplierId = buatSupplier("PT Grosir");

        PembelianService.HasilNota ok = service.catat(nota(supplierId, List.of(
                new PembelianService.BarisNota(produkId, "DUS", 2, 100_000_000, 5_000_000))));
        assertEquals(200_000_000 - 5_000_000, ok.totalBayar());

        ServiceException e = assertThrows(ServiceException.class, () -> service.catat(
                nota(supplierId, List.of(new PembelianService.BarisNota(produkId, "PCS", 2, 100_000, 200_001)))));
        assertTrue(e.getMessage().contains("diskon"));
    }

    @Test
    @DisplayName("Produk tanpa rasio tidak bisa dibeli per DUS")
    void dusTanpaRasioDitolak() throws SQLException {
        long produkId = buatProduk("Tisu Test", 0, 0, null, 1_300_000);
        long supplierId = buatSupplier("PT Grosir");

        ServiceException e = assertThrows(ServiceException.class,
                () -> service.catat(nota(supplierId, List.of(dus(produkId, 1, 5_000_000)))));
        assertTrue(e.getMessage().contains("rasio"));
    }

    @Test
    @DisplayName("Rollback: satu baris gagal menggagalkan seluruh nota — tidak ada stok/HPP/nota tersimpan")
    void rollbackBersih() throws SQLException {
        long produkOk = buatProduk("Beras Test", 10, 500_000, null, 7_400_000);
        long supplierId = buatSupplier("UD Berkah");

        assertThrows(Exception.class, () -> service.catat(nota(supplierId, List.of(
                pcs(produkOk, 5, 600_000),
                pcs(999_999, 1, 100_000))))); // produk tidak ada → gagal di tengah

        assertTrue(pembelianDao.terbaru(10).isEmpty(), "nota tidak boleh tersimpan");
        Produk p = produkDao.cariId(produkOk).orElseThrow();
        assertEquals(10, p.getStokPcs(), "stok tidak boleh berubah");
        assertEquals(500_000, p.getHppTerkini(), "HPP tidak boleh berubah");
    }

    @Test
    @DisplayName("Dua baris produk yang sama dalam satu nota: HPP dihitung berurutan")
    void barisGandaProdukSama() throws SQLException {
        long produkId = buatProduk("Kopi Test", 0, 0, null, 1_650_000);
        long supplierId = buatSupplier("PT Grosir");

        service.catat(nota(supplierId, List.of(
                pcs(produkId, 10, 200_000),
                pcs(produkId, 10, 300_000))));

        Produk p = produkDao.cariId(produkId).orElseThrow();
        assertEquals(20, p.getStokPcs());
        assertEquals(250_000, p.getHppTerkini());
    }

    @Test
    @DisplayName("Snapshot rasio tidak berubah ketika rasio master diubah setelah nota")
    void rasioTerpakaiTerSnapshot() throws SQLException {
        long produkId = buatProduk("Susu Test", 0, 0, 24, 700_000);
        long supplierId = buatSupplier("PT Grosir");

        PembelianService.HasilNota hasil = service.catat(nota(supplierId, List.of(dus(produkId, 1, 12_000_000))));

        Produk master = produkDao.cariId(produkId).orElseThrow();
        master.setRasioKonversi(48);
        produkDao.ubah(master);

        PembelianDetail d = pembelianDao.detailUntuk(hasil.pembelianId()).get(0);
        assertEquals(Integer.valueOf(24), d.getRasioTerpakai());
        assertEquals(Integer.valueOf(48), produkDao.cariId(produkId).orElseThrow().getRasioKonversi());
    }

    @Test
    @DisplayName("Harga beli 0 (barang bonus) diizinkan; subtotal 0")
    void hargaNolBoleh() throws SQLException {
        long produkId = buatProduk("Bonus Test", 10, 100_000, null, 500_000);
        long supplierId = buatSupplier("PT Grosir");

        PembelianService.HasilNota hasil = service.catat(nota(supplierId, List.of(pcs(produkId, 5, 0))));

        assertEquals(0, hasil.totalBayar());
        Produk p = produkDao.cariId(produkId).orElseThrow();
        assertEquals(15, p.getStokPcs());
        // HPP turun karena 5 pcs masuk tanpa biaya: (10*100.000 + 0) / 15 = 66.666,67 -> 66.667 sen... dihitung HALF_UP
        assertEquals(66_667, p.getHppTerkini());
    }

    @Test
    @DisplayName("Nota tanpa baris / nomor nota kosong / qty 0 ditolak")
    void validasiDasar() throws SQLException {
        long produkId = buatProduk("Validasi Test", 0, 0, null, 100_000);
        long supplierId = buatSupplier("PT Grosir");

        assertThrows(ServiceException.class, () -> service.catat(nota(supplierId, List.of())));

        PembelianService.PermintaanNota tanpaNomor = new PembelianService.PermintaanNota(
                supplierId, 1L, null, "  ", null, null, List.of(pcs(produkId, 1, 100_000)));
        assertThrows(ServiceException.class, () -> service.catat(tanpaNomor));

        assertThrows(ServiceException.class, () -> service.catat(nota(supplierId, List.of(pcs(produkId, 0, 100_000)))));
    }

    @Test
    @DisplayName("Supplier/produk nonaktif atau tidak ada ditolak; tanggal salah format ditolak")
    void referensiDanTanggal() throws SQLException {
        long produkId = buatProduk("Ref Test", 0, 0, null, 100_000);
        long supplierId = buatSupplier("PT Grosir");

        assertThrows(ServiceException.class,
                () -> service.catat(nota(999_999, List.of(pcs(produkId, 1, 100_000)))));
        assertThrows(ServiceException.class,
                () -> service.catat(nota(supplierId, List.of(pcs(999_999, 1, 100_000)))));

        supplierDao.setAktif(supplierId, false);
        assertThrows(ServiceException.class,
                () -> service.catat(nota(supplierId, List.of(pcs(produkId, 1, 100_000)))));
        supplierDao.setAktif(supplierId, true);

        PembelianService.PermintaanNota tanggalSalah = new PembelianService.PermintaanNota(
                supplierId, 1L, "01/12/2026", "INV-1", null, null, List.of(pcs(produkId, 1, 100_000)));
        assertThrows(ServiceException.class, () -> service.catat(tanggalSalah));
    }

    @Test
    @DisplayName("Tanggal kosong = hari ini; metode bayar default TUNAI; nomor nota tersimpan")
    void defaultNota() throws SQLException {
        long produkId = buatProduk("Default Test", 0, 0, null, 100_000);
        long supplierId = buatSupplier("PT Grosir");

        PembelianService.HasilNota hasil = service.catat(nota(supplierId, List.of(pcs(produkId, 1, 100_000))));

        Pembelian tersimpan = pembelianDao.cariId(hasil.pembelianId()).orElseThrow();
        assertEquals(LocalDate.now().format(java.time.format.DateTimeFormatter.ISO_LOCAL_DATE), tersimpan.getTanggal());
        assertEquals("TUNAI", tersimpan.getMetodeBayar());
        assertEquals("INV-TEST-001", tersimpan.getNomorNota());
        assertEquals(TanggalWaktu.hariIni(), tersimpan.getTanggal());
    }

    @Test
    @DisplayName("Cash disbursement TUNAI tersimpan apa adanya")
    void metodeBayarTersimpan() throws SQLException {
        long produkId = buatProduk("Metode Test", 0, 0, null, 100_000);
        long supplierId = buatSupplier("PT Grosir");

        PembelianService.PermintaanNota req = new PembelianService.PermintaanNota(
                supplierId, 1L, "2026-12-01", "INV-2026-001", "TUNAI", "catatan nota", List.of(pcs(produkId, 2, 250_000)));
        PembelianService.HasilNota hasil = service.catat(req);

        Pembelian tersimpan = pembelianDao.cariId(hasil.pembelianId()).orElseThrow();
        assertEquals("2026-12-01", tersimpan.getTanggal());
        assertEquals("catatan nota", tersimpan.getCatatan());
        assertEquals(500_000, tersimpan.getTotalBayar());
    }
}
