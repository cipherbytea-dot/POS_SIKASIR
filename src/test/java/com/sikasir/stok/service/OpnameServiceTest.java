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
import com.sikasir.stok.db.Koneksi;
import com.sikasir.stok.db.Skema;
import com.sikasir.stok.model.Produk;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class OpnameServiceTest {

    private static final long FULAN = 1;

    @TempDir
    Path tempDir;

    private String url;
    private Connection conn;               // koneksi pemantau
    private OpnameService service;
    private ProdukDao produkDao;
    private AuditLogDao auditLogDao;
    private long kategoriId = -1;

    @BeforeEach
    void siapkan() throws SQLException {
        url = "jdbc:sqlite:" + tempDir.resolve("test-opname.db");
        try (Connection bootstrap = Koneksi.buka(url)) {
            Skema.inisialisasi(bootstrap);
        }
        conn = Koneksi.buka(url);
        service = new OpnameService(() -> Koneksi.buka(url));
        produkDao = new ProdukDao(conn);
        auditLogDao = new AuditLogDao(conn);
    }

    @AfterEach
    void bersihkan() throws SQLException {
        conn.close();
    }

    private long buatProduk(String nama, int stok, long hpp) throws SQLException {
        if (kategoriId < 0) {
            try (var ps = conn.prepareStatement("INSERT INTO kategori_produk (nama, urutan, aktif) VALUES ('Snack', 1, 1)")) {
                ps.executeUpdate();
            }
            try (var rs = conn.prepareStatement("SELECT id FROM kategori_produk").executeQuery()) {
                rs.next();
                kategoriId = rs.getLong(1);
            }
        }
        Produk p = new Produk();
        p.setNama(nama);
        p.setKategoriId(kategoriId);
        p.setHargaJual(1_000_000);
        p.setStokPcs(stok);
        p.setHppTerkini(hpp);
        p.setStokMinimum(1);
        p.setAktif(true);
        return produkDao.insert(p);
    }

    @Test
    @DisplayName("Patokan PLAN §3.4 #6: 5 pcs kurang × 6.800 = Rp 34.000 kerugian (3.400.000 sen), positif")
    void kerugianRoma() throws SQLException {
        long roma = buatProduk("Roma Malkist", 24, 680_000); // hpp Rp 6.800
        OpnameService.RingkasanOpname hasil = service.catat(FULAN,
                List.of(new OpnameService.ItemOpname(roma, 19)));

        assertEquals(3_400_000, hasil.totalKerugian());
        assertHasil(hasil.baris().get(0), -5, 3_400_000);
        assertEquals(19, produkDao.cariId(roma).orElseThrow().getStokPcs());
    }

    @Test
    @DisplayName("Surplus: kerugian 0; stok disesuaikan naik; audit tetap tercatat")
    void surplusTercatat() throws SQLException {
        long p = buatProduk("Surplus Test", 10, 250_000);
        OpnameService.RingkasanOpname hasil = service.catat(FULAN,
                List.of(new OpnameService.ItemOpname(p, 13)));

        assertEquals(0, hasil.totalKerugian());
        assertEquals(0, hasil.baris().get(0).kerugianSen());
        assertEquals(13, produkDao.cariId(p).orElseThrow().getStokPcs());
        assertTrue(auditLogDao.terbaru(10).stream()
                .anyMatch(a -> a.getAksi().equals("STOCK_OPNAME") && a.getDetail().contains("\"selisih_pcs\":3")));
    }

    @Test
    @DisplayName("Patokan: 3 pcs kurang × Rp 2.486 = Rp 7.458 → 745.800 sen")
    void kerugianTigaBuah() throws SQLException {
        long p = buatProduk("Aqua Test", 50, 248_600); // hpp Rp 2.486
        OpnameService.RingkasanOpname hasil = service.catat(FULAN,
                List.of(new OpnameService.ItemOpname(p, 47)));
        assertEquals(745_800, hasil.totalKerugian());
    }

    @Test
    @DisplayName("Detail audit memuat stok_sistem, stok_fisik, selisih, hpp, nilai kerugian")
    void auditLengkap() throws SQLException {
        long p = buatProduk("Audit Test", 24, 680_000);
        service.catat(FULAN, List.of(new OpnameService.ItemOpname(p, 19)));

        var log = auditLogDao.terbaru(1).get(0);
        assertEquals("STOCK_OPNAME", log.getAksi());
        assertEquals("produk", log.getEntitas());
        assertEquals(FULAN, log.getUserId());
        assertTrue(log.getDetail().contains("\"stok_sistem\":24"));
        assertTrue(log.getDetail().contains("\"stok_fisik\":19"));
        assertTrue(log.getDetail().contains("\"selisih_pcs\":-5"));
        assertTrue(log.getDetail().contains("\"hpp_sen_saat_opname\":680000"));
        assertTrue(log.getDetail().contains("\"nilai_kerugian_sen\":3400000"));
    }

    @Test
    @DisplayName("Rollback: satu baris gagal menggagalkan seluruh opname")
    void rollbackBersih() throws SQLException {
        long valid = buatProduk("Rollback Test", 10, 100_000);
        assertThrows(Exception.class, () -> service.catat(FULAN, List.of(
                new OpnameService.ItemOpname(valid, 7),
                new OpnameService.ItemOpname(999_999, 1))));

        assertEquals(10, produkDao.cariId(valid).orElseThrow().getStokPcs(),
                "stok produk valid tidak boleh berubah saat rollback");
        assertTrue(auditLogDao.terbaru(10).stream().noneMatch(a -> a.getAksi().equals("STOCK_OPNAME")));
    }

    @Test
    @DisplayName("Validasi: daftar kosong, fisik negatif, produk/pengguna tidak ada ditolak")
    void validasi() throws SQLException {
        long p = buatProduk("Validasi Test", 10, 100_000);
        assertThrows(ServiceException.class, () -> service.catat(FULAN, List.of()));
        assertThrows(ServiceException.class, () -> service.catat(FULAN,
                List.of(new OpnameService.ItemOpname(p, -1))));
        assertThrows(ServiceException.class, () -> service.catat(FULAN,
                List.of(new OpnameService.ItemOpname(999_999, 1))));
        assertThrows(ServiceException.class, () -> service.catat(999_999,
                List.of(new OpnameService.ItemOpname(p, 1))));
    }

    private void assertHasil(OpnameService.HasilOpname baris, int selisih, long kerugian) {
        assertEquals(selisih, baris.selisih());
        assertEquals(kerugian, baris.kerugianSen());
    }
}
