package com.sikasir.stok.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import com.sikasir.stok.dao.AuditLogDao;
import com.sikasir.stok.dao.PenjualanDao;
import com.sikasir.stok.dao.SesiKasirDao;
import com.sikasir.stok.dao.ProdukDao;
import com.sikasir.stok.db.Koneksi;
import com.sikasir.stok.db.Skema;
import com.sikasir.stok.model.Penjualan;
import com.sikasir.stok.model.SesiKasir;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SeederServiceTest {

    @TempDir
    Path tempDir;

    private String url;
    private Connection conn;               // koneksi pemantau
    private SeederService seeder;
    private ProdukDao produkDao;
    private PenjualanDao penjualanDao;
    private SesiKasirDao sesiDao;
    private AuditLogDao auditLogDao;

    @BeforeEach
    void siapkan() throws SQLException {
        url = "jdbc:sqlite:" + tempDir.resolve("test-seeder.db");
        try (Connection bootstrap = Koneksi.buka(url)) {
            Skema.inisialisasi(bootstrap);
        }
        conn = Koneksi.buka(url);
        seeder = new SeederService(() -> Koneksi.buka(url));
        produkDao = new ProdukDao(conn);
        penjualanDao = new PenjualanDao(conn);
        sesiDao = new SesiKasirDao(conn);
        auditLogDao = new AuditLogDao(conn);
    }

    @AfterEach
    void bersihkan() throws SQLException {
        conn.close();
    }

    @Test
    @DisplayName("Seeder mengisi kategori, supplier, produk, nota, sesi, penjualan sesuai PLAN §3.6")
    void isiDataDemo() {
        SeederService.HasilSeed hasil = seeder.muatDataDemo();

        assertEquals(6, hasil.kategori());
        assertEquals(4, hasil.supplier());
        assertEquals(12, hasil.produk());
        assertEquals(9, hasil.nota());
        assertEquals(47, hasil.penjualan());
        assertEquals(5, hasil.sesi());
    }

    @Test
    @DisplayName("Seeder menolak dijalankan dua kali (tidak merusak data yang ada)")
    void idempoten() {
        seeder.muatDataDemo();
        assertThrows(ServiceException.class, () -> seeder.muatDataDemo());
    }

    @Test
    @DisplayName("Foto L02: aktivitas terakhir #0047 = Roma 2 + SilverQueen 1 = Rp 42.500 (POS berikutnya #0048)")
    void transaksiTerakhirSesuaiFoto() throws SQLException {
        seeder.muatDataDemo();

        List<Penjualan> semua = penjualanDao.terbaru(1);
        assertEquals(1, semua.size());
        Penjualan terakhir = semua.get(0);
        assertEquals(4_250_000, terakhir.getTotal());
        assertEquals(5_000_000, terakhir.getBayarTunai());
        assertEquals(750_000, terakhir.getKembalian());
        assertEquals(47L, terakhir.getId());

        long item = penjualanDao.detailUntuk(terakhir.getId()).stream()
                .mapToInt(d -> d.getQtyPcs()).sum();
        assertEquals(3, item);
    }

    @Test
    @DisplayName("Transaksi VOID 'Salah input jumlah barang' senilai Rp 18.000 tercatat dengan benar")
    void transaksiVoidDemo() throws SQLException {
        seeder.muatDataDemo();

        List<Penjualan> voidTrx = penjualanDao.terbaru(50).stream()
                .filter(p -> p.getStatus().equals("VOID")).toList();
        assertEquals(1, voidTrx.size());
        assertEquals(1_800_000, voidTrx.get(0).getTotal());
        assertTrue(auditLogDao.terbaru(50).stream().anyMatch(a ->
                a.getAksi().equals("VOID_PENJUALAN") && a.getDetail().contains("Salah input jumlah barang")
                        && a.getDetail().contains("\"jumlah_item\":2")));
    }

    @Test
    @DisplayName("Sesi: 4 TUTUP + 1 AKTIF; sesi kurang Rp 12.000 bercatatan; opname Roma 24→19 tercatat")
    void sesiDanOpname() throws SQLException {
        seeder.muatDataDemo();

        List<SesiKasir> riwayat = sesiDao.riwayat(10);
        assertEquals(5, riwayat.size());
        assertEquals(1, riwayat.stream().filter(s -> s.getStatus().equals("AKTIF")).count());
        // PLAN §3.6: sesi demo bernomor #08-#12, sesi AKTIF adalah #12.
        assertEquals(8L, riwayat.stream().mapToLong(SesiKasir::getId).min().orElseThrow());
        assertEquals(12L, riwayat.stream().mapToLong(SesiKasir::getId).max().orElseThrow());
        assertEquals(12L, riwayat.stream()
                .filter(s -> s.getStatus().equals("AKTIF")).findFirst().orElseThrow().getId());

        SesiKasir sesiKurang = riwayat.stream()
                .filter(s -> s.getSelisih() != null && s.getSelisih() == -1_200_000L)
                .findFirst().orElseThrow();
        assertEquals("TUTUP", sesiKurang.getStatus());
        assertTrue(sesiKurang.getCatatanSelisih().contains("12.000"));

        ProdukDao pd = produkDao;
        List<com.sikasir.stok.model.Produk> produk = pd.cari("Roma", null, 10, 0);
        assertEquals(1, produk.size());
        assertEquals(19, produk.get(0).getStokPcs());

        assertTrue(auditLogDao.terbaru(50).stream().anyMatch(a ->
                a.getAksi().equals("STOCK_OPNAME") && a.getDetail().contains("\"nilai_kerugian_sen\":3400000")));
        assertTrue(auditLogDao.terbaru(50).stream().anyMatch(a -> a.getAksi().equals("BACKUP")));
    }
}
