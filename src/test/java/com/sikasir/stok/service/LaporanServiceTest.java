package com.sikasir.stok.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import com.sikasir.stok.dao.AuditLogDao;
import com.sikasir.stok.dao.PembelianDao;
import com.sikasir.stok.dao.PenjualanDao;
import com.sikasir.stok.dao.ProdukDao;
import com.sikasir.stok.dao.SesiKasirDao;
import com.sikasir.stok.dao.SupplierDao;
import com.sikasir.stok.db.Koneksi;
import com.sikasir.stok.db.Skema;
import com.sikasir.stok.model.AuditLog;
import com.sikasir.stok.model.Penjualan;
import com.sikasir.stok.model.PenjualanDetail;
import com.sikasir.stok.model.Produk;
import com.sikasir.stok.model.Supplier;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LaporanServiceTest {

    @TempDir
    Path tempDir;

    private String url;
    private Connection conn;               // koneksi pemantau
    private LaporanService service;
    private ProdukDao produkDao;
    private PenjualanDao penjualanDao;
    private SesiKasirDao sesiDao;
    private PembelianDao pembelianDao;
    private SupplierDao supplierDao;
    private AuditLogDao auditLogDao;
    private long kategoriId;

    @BeforeEach
    void siapkan() throws SQLException {
        url = "jdbc:sqlite:" + tempDir.resolve("test-laporan.db");
        try (Connection bootstrap = Koneksi.buka(url)) {
            Skema.inisialisasi(bootstrap);
        }
        conn = Koneksi.buka(url);
        service = new LaporanService(() -> Koneksi.buka(url));
        produkDao = new ProdukDao(conn);
        penjualanDao = new PenjualanDao(conn);
        sesiDao = new SesiKasirDao(conn);
        pembelianDao = new PembelianDao(conn);
        supplierDao = new SupplierDao(conn);
        auditLogDao = new AuditLogDao(conn);
        try (var ps = conn.prepareStatement("INSERT INTO kategori_produk (nama, urutan, aktif) VALUES ('Snack', 1, 1)")) {
            ps.executeUpdate();
        }
        try (var rs = conn.prepareStatement("SELECT id FROM kategori_produk").executeQuery()) {
            rs.next();
            kategoriId = rs.getLong(1);
        }
    }

    @AfterEach
    void bersihkan() throws SQLException {
        conn.close();
    }

    private long buatProduk(String nama, long harga, long hpp) {
        Produk p = new Produk();
        p.setNama(nama);
        p.setKategoriId(kategoriId);
        p.setHargaJual(harga);
        p.setStokPcs(100);
        p.setHppTerkini(hpp);
        p.setStokMinimum(1);
        p.setAktif(true);
        return produkDao.insert(p);
    }

    private long sesiBaru(String mulai) {
        com.sikasir.stok.model.SesiKasir s = new com.sikasir.stok.model.SesiKasir();
        s.setDibukaOlehUserId(2);
        s.setMulai(mulai);
        s.setModalAwal(30_000_000);
        return sesiDao.buka(s);
    }

    private long jual(long sesiId, long produkId, int qty, long harga, long hpp, String waktu, boolean voidIni) {
        Penjualan p = new Penjualan();
        p.setUserId(2);
        p.setSesiId(sesiId);
        p.setWaktu(waktu);
        p.setTotal(qty * harga);
        p.setBayarTunai(p.getTotal());
        p.setKembalian(0);
        p.setMetodeBayar("TUNAI");
        p.setStatus("LUNAS");
        long id = penjualanDao.insert(p);
        PenjualanDetail d = new PenjualanDetail();
        d.setPenjualanId(id);
        d.setProdukId(produkId);
        d.setNamaProdukSnapshot("Produk");
        d.setQtyPcs(qty);
        d.setHargaJualSatuan(harga);
        d.setSubtotal(qty * harga);
        d.setHppSatuanSnapshot(hpp);
        penjualanDao.insertDetail(d);
        if (voidIni) {
            penjualanDao.setVoid(id, 1, "uji void", waktu);
        }
        return id;
    }

    private void auditOpname(String waktu, long kerugianSen) {
        AuditLog log = new AuditLog();
        log.setWaktu(waktu);
        log.setUserId(1L);
        log.setAksi("STOCK_OPNAME");
        log.setEntitas("produk");
        log.setDetail("{\"nama\":\"X\",\"stok_sistem\":10,\"stok_fisik\":8,\"selisih_pcs\":-2,"
                + "\"hpp_sen_saat_opname\":375000,\"nilai_kerugian_sen\":" + kerugianSen + "}");
        auditLogDao.insert(log);
    }

    @Test
    @DisplayName("Laba rugi: VOID dikecualikan; kerugian susut dikurangkan dari laba kotor")
    void labaRugiDasar() {
        long p1 = buatProduk("Roma", 900_000, 680_000);
        long sesi = sesiBaru("2026-12-01 08:00:00");
        // 3 x 900.000 = 2.700.000 omzet; hpp 3 x 680.000 = 2.040.000 → laba kotor 660.000
        jual(sesi, p1, 3, 900_000, 680_000, "2026-12-01 10:00:00", false);
        // transaksi VOID — tidak boleh masuk perhitungan
        jual(sesi, p1, 1, 900_000, 680_000, "2026-12-01 11:00:00", true);
        auditOpname("2026-12-01 12:00:00", 250_000);

        var hasil = service.labaRugi(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 1));
        assertEquals(2_700_000, hasil.omzet());
        assertEquals(2_040_000, hasil.hpp());
        assertEquals(660_000, hasil.labaKotor());
        assertEquals(250_000, hasil.kerugianSusut());
        assertEquals(410_000, hasil.labaSetelahSusut());
        assertEquals(1, hasil.jumlahTransaksi());
    }

    @Test
    @DisplayName("Kerugian susut di luar rentang tanggal tidak ikut dihitung")
    void susutDiLuarRentang() {
        long p1 = buatProduk("Aqua", 400_000, 250_000);
        long sesi = sesiBaru("2026-12-01 08:00:00");
        jual(sesi, p1, 1, 400_000, 250_000, "2026-12-01 10:00:00", false);
        auditOpname("2026-11-30 09:00:00", 999_000); // hari sebelumnya — di luar rentang

        var hasil = service.labaRugi(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 1));
        assertEquals(0, hasil.kerugianSusut());
    }

    @Test
    @DisplayName("Omzet harian dikelompokkan per tanggal")
    void omzetPerHari() {
        long p1 = buatProduk("Aqua", 400_000, 250_000);
        long sesi = sesiBaru("2026-12-01 08:00:00");
        jual(sesi, p1, 2, 400_000, 250_000, "2026-12-01 10:00:00", false);
        jual(sesi, p1, 1, 400_000, 250_000, "2026-12-02 10:00:00", false);

        List<LaporanService.OmzetPerHari> hasil =
                service.omzetHarian(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 2));
        assertEquals(2, hasil.size());
        assertEquals("2026-12-01", hasil.get(0).tanggal());
        assertEquals(800_000, hasil.get(0).omzet());
        assertEquals(400_000, hasil.get(1).omzet());
    }

    @Test
    @DisplayName("Laba per kategori diurutkan menurun")
    void labaPerKategori() {
        long p1 = buatProduk("Snack A", 1_000_000, 400_000);
        long sesi = sesiBaru("2026-12-01 08:00:00");
        jual(sesi, p1, 2, 1_000_000, 400_000, "2026-12-01 10:00:00", false);

        List<LaporanService.LabaKategori> hasil =
                service.labaPerKategori(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 1));
        assertEquals(1, hasil.size());
        assertEquals("Snack", hasil.get(0).kategori());
        assertEquals(2_000_000, hasil.get(0).omzet());
        assertEquals(1_200_000, hasil.get(0).laba());
    }

    @Test
    @DisplayName("Rekap pembelian: jumlah nota, total, pcs")
    void rekapPembelian() {
        Supplier s = new Supplier();
        s.setNama("PT Grosir Uji");
        s.setAktif(true);
        long supplierId = supplierDao.insert(s);

        com.sikasir.stok.model.Pembelian pembelian = new com.sikasir.stok.model.Pembelian();
        pembelian.setSupplierId(supplierId);
        pembelian.setUserId(2);
        pembelian.setTanggal("2026-12-01");
        pembelian.setNomorNota("INV-TEST-001");
        pembelian.setMetodeBayar("TUNAI");
        pembelian.setTotalBayar(1_000_000);
        long pembelianId = pembelianDao.insert(pembelian);
        com.sikasir.stok.model.PembelianDetail d = new com.sikasir.stok.model.PembelianDetail();
        d.setPembelianId(pembelianId);
        d.setProdukId(buatProduk("Aqua", 400_000, 250_000));
        d.setSatuan("PCS");
        d.setQtyPcs(10);
        d.setHargaBeliPerPcs(100_000);
        d.setDiskon(0);
        d.setSubtotal(1_000_000);
        pembelianDao.insertDetail(d);

        LaporanService.RekapPembelian hasil =
                service.rekapPembelian(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));
        assertEquals(1, hasil.jumlahNota());
        assertEquals(1_000_000, hasil.totalPembelian());
        assertEquals(10, hasil.totalPcs());
        assertEquals("INV-TEST-001", hasil.nota().get(0).nomorNota());
    }

    @Test
    @DisplayName("Stok kedaluwarsa ≤ batas tampil; yang jauh tidak ikut")
    void stokKedaluwarsa() {
        // expired 5 hari dari hari ini → tampil pada batas 14 hari
        long p1 = buatProduk("Segera Kedaluwarsa", 400_000, 250_000);
        try (var ps = conn.prepareStatement("UPDATE produk SET tanggal_expired = ? WHERE id = ?")) {
            ps.setString(1, LocalDate.now().plusDays(5).toString());
            ps.setLong(2, p1);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
        long p2 = buatProduk("Aman", 400_000, 250_000);
        try (var ps = conn.prepareStatement("UPDATE produk SET tanggal_expired = ? WHERE id = ?")) {
            ps.setString(1, LocalDate.now().plusDays(60).toString());
            ps.setLong(2, p2);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }

        List<LaporanService.StokKedaluwarsa> hasil = service.stokKedaluwarsa(14);
        assertEquals(1, hasil.size());
        assertEquals("Segera Kedaluwarsa", hasil.get(0).nama());
        assertTrue(hasil.get(0).nilaiPersediaan() > 0);
    }

    @Test
    @DisplayName("Riwayat rekonsiliasi: sesi TUTUP tercantum dengan selisih & catatan")
    void riwayatRekonsiliasi() {
        long sesi = sesiBaru("2026-12-01 08:00:00");
        sesiDao.tutup(sesi, 33_850_000, -1_200_000, "kurang 12.000", 2, "2026-12-01 21:00:00");

        List<LaporanService.RingkasanSesi> riwayat = service.riwayatRekonsiliasi(10);
        assertEquals(1, riwayat.size());
        assertEquals("TUTUP", riwayat.get(0).status());
        assertEquals(-1_200_000L, riwayat.get(0).selisih());
        assertEquals("kurang 12.000", riwayat.get(0).catatanSelisih());
    }

    @Test
    @DisplayName("Ringkasan inventaris: hanya aktif; hitung menipis/habis/dekat kedaluwarsa")
    void ringkasanInventaris() throws SQLException {
        long habis = buatProduk("Habis", 400_000, 250_000);
        long tipis = buatProduk("Tipis", 400_000, 250_000);
        long dekat = buatProduk("Dekat Expired", 400_000, 250_000);
        long arsip = buatProduk("Arsip", 400_000, 250_000);
        aturProduk(habis, 0, 10, null, true);
        aturProduk(tipis, 5, 10, null, true);
        aturProduk(dekat, 20, 10, LocalDate.now().plusDays(5).toString(), true);
        aturProduk(arsip, 50, 10, null, false);

        LaporanService.RingkasanInventaris r = service.ringkasanInventaris(7);
        assertEquals(3, r.skuAktif());
        assertEquals(25, r.totalPcs());
        assertEquals(25 * 250_000L, r.valuasi());
        assertEquals(1, r.menipis());
        assertEquals(1, r.habis());
        assertEquals(1, r.dekatKedaluwarsa());
    }

    @Test
    @DisplayName("Jejak audit: terbaru dulu, username pelaku di-resolve, detail utuh")
    void jejakAudit() {
        auditOpname("2026-12-01 12:00:00", 750_000);
        AuditLog backup = new AuditLog();
        backup.setWaktu("2026-12-01 20:00:00");
        backup.setUserId(2L);
        backup.setAksi("BACKUP");
        backup.setEntitas("database");
        backup.setDetail("{\"file\":\"backup/sikasir-20261201.db\"}");
        auditLogDao.insert(backup);

        List<LaporanService.JejakAudit> hasil = service.jejakAudit(10);
        assertEquals(2, hasil.size());
        assertEquals("BACKUP", hasil.get(0).aksi());
        assertEquals("syamsu", hasil.get(0).pengguna());
        assertEquals("STOCK_OPNAME", hasil.get(1).aksi());
        assertEquals("fulan", hasil.get(1).pengguna());
        assertTrue(hasil.get(1).detail().contains("\"nilai_kerugian_sen\":750000"));
    }

    private void aturProduk(long id, int stok, int minimum, String expired, boolean aktif) throws SQLException {
        try (var ps = conn.prepareStatement(
                "UPDATE produk SET stok_pcs = ?, stok_minimum = ?, tanggal_expired = ?, aktif = ? WHERE id = ?")) {
            ps.setInt(1, stok);
            ps.setInt(2, minimum);
            ps.setString(3, expired);
            ps.setInt(4, aktif ? 1 : 0);
            ps.setLong(5, id);
            ps.executeUpdate();
        }
    }
}
