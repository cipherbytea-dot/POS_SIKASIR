package com.sikasir.stok.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import com.sikasir.stok.dao.AuditLogDao;
import com.sikasir.stok.dao.ProdukDao;
import com.sikasir.stok.dao.SesiKasirDao;
import com.sikasir.stok.db.Koneksi;
import com.sikasir.stok.db.Skema;
import com.sikasir.stok.model.Produk;
import com.sikasir.stok.model.SesiKasir;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SesiServiceTest {

    private static final long FULAN = 1;  // PEMILIK seed
    private static final long SYAMSU = 2; // KASIR seed

    @TempDir
    Path tempDir;

    private String url;
    private Connection conn;               // koneksi pemantau
    private SesiService sesiService;
    private PenjualanService penjualanService;
    private ProdukDao produkDao;
    private SesiKasirDao sesiDao;
    private AuditLogDao auditLogDao;

    @BeforeEach
    void siapkan() throws SQLException {
        url = "jdbc:sqlite:" + tempDir.resolve("test-sesi.db");
        try (Connection bootstrap = Koneksi.buka(url)) {
            Skema.inisialisasi(bootstrap);
        }
        conn = Koneksi.buka(url);
        sesiService = new SesiService(() -> Koneksi.buka(url));
        penjualanService = new PenjualanService(() -> Koneksi.buka(url));
        produkDao = new ProdukDao(conn);
        sesiDao = new SesiKasirDao(conn);
        auditLogDao = new AuditLogDao(conn);
    }

    @AfterEach
    void bersihkan() throws SQLException {
        conn.close();
    }

    private long buatProduk(String nama, int stok, long hargaJual, long hpp) throws SQLException {
        try (var ps = conn.prepareStatement("INSERT OR IGNORE INTO kategori_produk (nama, urutan, aktif) VALUES ('Snack', 1, 1)")) {
            ps.executeUpdate();
        }
        long kategoriId;
        try (var rs = conn.prepareStatement("SELECT id FROM kategori_produk WHERE nama = 'Snack'").executeQuery()) {
            rs.next();
            kategoriId = rs.getLong(1);
        }
        Produk p = new Produk();
        p.setNama(nama);
        p.setKategoriId(kategoriId);
        p.setHargaJual(hargaJual);
        p.setStokPcs(stok);
        p.setHppTerkini(hpp);
        p.setStokMinimum(1);
        p.setAktif(true);
        return produkDao.insert(p);
    }

    private long jual(long userId, long produkId, int qty, long bayar) {
        return penjualanService.jual(new PenjualanService.PermintaanPenjualan(
                userId, List.of(new PenjualanService.ItemKeranjang(produkId, qty)), bayar)).penjualanId();
    }

    @Test
    @DisplayName("Buka sesi: default modal 0 bila belum ada histori; eksplisit bila diisi; buka kedua ditolak")
    void bukaSesiDasar() {
        SesiKasir pertama = sesiService.bukaSesi(SYAMSU, null);
        assertEquals(0, pertama.getModalAwal());
        assertThrows(ServiceException.class, () -> sesiService.bukaSesi(SYAMSU, 300_000L));
    }

    @Test
    @DisplayName("Sesi berikutnya default modal = uang fisik sesi sebelumnya")
    void modalDefaultDariSesiSebelumnya() {
        sesiService.bukaSesi(SYAMSU, 500_000L);
        sesiService.tutupSesi(SYAMSU, "123456".toCharArray(), 420_000, "selisih kurang Rp 800");

        SesiKasir berikutnya = sesiService.bukaSesi(SYAMSU, null);
        assertEquals(420_000, berikutnya.getModalAwal());
    }

    @Test
    @DisplayName("Nomor sesi berikutnya dan modal awal disarankan membaca sesi TUTUP terakhir")
    void nomorDanModalDisarankan() {
        assertEquals(1, sesiService.nomorBerikutnya());
        assertEquals(0, sesiService.modalAwalDisarankan());

        sesiService.bukaSesi(SYAMSU, 500_000L);
        assertEquals(2, sesiService.nomorBerikutnya());
        sesiService.tutupSesi(SYAMSU, "123456".toCharArray(), 420_000L, "kurang Rp 800");

        assertEquals(2, sesiService.nomorBerikutnya());
        assertEquals(420_000L, sesiService.modalAwalDisarankan());
    }

    @Test
    @DisplayName("Patokan rekonsiliasi: 300.000 + 1.045.000 − 45.000 = 1.300.000; fisik 1.288.000 → kurang 12.000, catatan wajib")
    void rekonsiliasiPatokan() throws SQLException {
        long p = buatProduk("Beras Patokan", 100, 10_450_000, 8_000_000); // Rp 104.500/pcs
        sesiService.bukaSesi(SYAMSU, 30_000_000L);
        jual(SYAMSU, p, 10, 200_000_000); // 1.045.000.00 sen = Rp 1.045.000

        sesiService.catatPengeluaran(4_500_000, "Beli plastik"); // Rp 45.000

        // pratinjau: saldo seharusnya 130.000.000 sen
        SesiService.RingkasanRekonsiliasi pratinjau = sesiService.pratinjau(128_800_000L);
        assertEquals(130_000_000, pratinjau.saldoSeharusnya());
        assertEquals(-1_200_000, pratinjau.selisih());

        // tanpa catatan → ditolak
        assertThrows(ServiceException.class,
                () -> sesiService.tutupSesi(SYAMSU, "123456".toCharArray(), 128_800_000, null));

        SesiService.RingkasanRekonsiliasi hasil =
                sesiService.tutupSesi(SYAMSU, "123456".toCharArray(), 128_800_000, "Kurang Rp 12.000 (uang kurang)");
        assertEquals(-1_200_000, hasil.selisih());
        assertEquals("TUTUP", sesiDao.cariId(hasil.sesiId()).orElseThrow().getStatus());
    }

    @Test
    @DisplayName("Selisih nol: catatan tidak wajib; uang fisik pas")
    void tutupPas() throws SQLException {
        long p = buatProduk("Pas Test", 10, 100_000, 50_000);
        sesiService.bukaSesi(SYAMSU, 10_000_000L);
        jual(SYAMSU, p, 1, 100_000);
        SesiService.RingkasanRekonsiliasi hasil =
                sesiService.tutupSesi(SYAMSU, "123456".toCharArray(), 10_100_000, null);
        assertEquals(0, hasil.selisih());
        assertTrue(hasil.saldoSeharusnya() > 0);
    }

    @Test
    @DisplayName("Tutup sesi: PIN salah ditolak; PEMILIK tidak boleh menutup (wajib Kasir)")
    void tutupAksesDanPin() {
        sesiService.bukaSesi(SYAMSU, 0L);
        assertThrows(ServiceException.class,
                () -> sesiService.tutupSesi(SYAMSU, "000000".toCharArray(), 0, null));
        assertThrows(ServiceException.class,
                () -> sesiService.tutupSesi(FULAN, "654321".toCharArray(), 0, null));
    }

    @Test
    @DisplayName("Void sesi berjalan: stok kembali, tidak mengurangi saldo, audit tercatat")
    void voidSesiBerjalan() throws SQLException {
        long p = buatProduk("Void Test", 5, 400_000, 248_571);
        sesiService.bukaSesi(SYAMSU, 30_000_000L);
        long trx = jual(SYAMSU, p, 2, 1_000_000);

        sesiService.voidPenjualan(trx, FULAN, "654321".toCharArray(), "Salah input jumlah");

        assertEquals(5, produkDao.cariId(p).orElseThrow().getStokPcs());
        SesiService.RingkasanRekonsiliasi pratinjau = sesiService.pratinjau(null);
        assertEquals(0, pratinjau.tunaiPenjualan(), "penjualan VOID tidak dihitung sebagai tunai");
        assertEquals(0, pratinjau.penyesuaianVoid(), "void sesi berjalan tanpa penyesuaian");

        var audit = auditLogDao.terbaru(10).stream()
                .filter(a -> a.getAksi().equals("VOID_PENJUALAN")).toList();
        assertEquals(1, audit.size());
        assertTrue(audit.get(0).getDetail().contains("\"lintas_sesi\":false"));
    }

    @Test
    @DisplayName("Void lintas sesi: penyesuaian_void masuk sesi AKTIF dan mengurangi saldo")
    void voidLintasSesi() throws SQLException {
        long p = buatProduk("Lintas Test", 10, 1_000_000, 600_000);
        sesiService.bukaSesi(SYAMSU, 30_000_000L);
        long trx = jual(SYAMSU, p, 2, 2_000_000); // Rp 20.000
        // tutup sesi pertama dengan uang pas (tanpa fisik: hitung manual)
        SesiKasir sesi1 = sesiDao.sesiAktif().orElseThrow();
        long fisik1 = sesi1.getModalAwal() + 2_000_000;
        sesiService.tutupSesi(SYAMSU, "123456".toCharArray(), fisik1, null);

        // sesi kedua berjalan; void transaksi sesi pertama
        sesiService.bukaSesi(SYAMSU, fisik1);
        sesiService.voidPenjualan(trx, FULAN, "654321".toCharArray(), "Pembeli komplain, barang dikembalikan");

        SesiKasir sesi2 = sesiDao.sesiAktif().orElseThrow();
        assertEquals(2_000_000, sesi2.getPenyesuaianVoid());
        SesiService.RingkasanRekonsiliasi pratinjau = sesiService.pratinjau(null);
        assertEquals(fisik1 - 2_000_000, pratinjau.saldoSeharusnya());

        var audit = auditLogDao.terbaru(10).stream()
                .filter(a -> a.getAksi().equals("VOID_PENJUALAN")).toList();
        assertTrue(audit.get(0).getDetail().contains("\"lintas_sesi\":true"));
    }

    @Test
    @DisplayName("Void: hanya PEMILIK, alasan wajib, hanya sekali, wajib ada sesi AKTIF")
    void voidAturan() throws SQLException {
        long p = buatProduk("Aturan Test", 10, 1_000_000, 500_000);
        sesiService.bukaSesi(SYAMSU, 0L);
        long trx = jual(SYAMSU, p, 1, 1_000_000);
        sesiService.tutupSesi(SYAMSU, "123456".toCharArray(), 1_000_000, null);

        // tanpa sesi AKTIF → ditolak dengan pesan sesuai PLAN
        ServiceException e1 = assertThrows(ServiceException.class,
                () -> sesiService.voidPenjualan(trx, FULAN, "654321".toCharArray(), "telat"));
        assertTrue(e1.getMessage().contains("buka sesi kas"));

        // buka sesi lagi: tanpa alasan ditolak; kasir ditolak; void pertama berhasil; void ganda ditolak
        sesiService.bukaSesi(SYAMSU, 0L);
        assertThrows(ServiceException.class,
                () -> sesiService.voidPenjualan(trx, FULAN, "654321".toCharArray(), "  "));
        assertThrows(ServiceException.class,
                () -> sesiService.voidPenjualan(trx, SYAMSU, "123456".toCharArray(), "alasan"));
        sesiService.voidPenjualan(trx, FULAN, "654321".toCharArray(), "Salah input");
        assertThrows(ServiceException.class,
                () -> sesiService.voidPenjualan(trx, FULAN, "654321".toCharArray(), "lagi"));
    }

    @Test
    @DisplayName("Catat pengeluaran: mengurangi saldo seharusnya; nominal 0 ditolak")
    void catatPengeluaran() throws SQLException {
        long p = buatProduk("Keluaran Test", 10, 1_000_000, 500_000);
        sesiService.bukaSesi(SYAMSU, 10_000_000L);
        jual(SYAMSU, p, 1, 1_000_000);
        sesiService.catatPengeluaran(450_000, "Beli plastik & lakban");

        SesiService.RingkasanRekonsiliasi pratinjau = sesiService.pratinjau(null);
        assertEquals(450_000, pratinjau.pengeluaran());
        assertEquals(10_000_000 + 1_000_000 - 450_000, pratinjau.saldoSeharusnya());

        assertThrows(ServiceException.class, () -> sesiService.catatPengeluaran(0, "nol"));
    }
}
