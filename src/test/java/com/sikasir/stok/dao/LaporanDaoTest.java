package com.sikasir.stok.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import com.sikasir.stok.model.Pembelian;
import com.sikasir.stok.model.PembelianDetail;
import com.sikasir.stok.model.Penjualan;
import com.sikasir.stok.model.PenjualanDetail;
import com.sikasir.stok.model.Produk;
import com.sikasir.stok.model.SesiKasir;
import com.sikasir.stok.model.Supplier;

import org.junit.jupiter.api.Test;

/** Test langsung untuk LaporanDao (agregasi read-only lintas tabel). */
class LaporanDaoTest extends DukunganDaoTest {

    private PembelianDao pembelianDao;
    private PenjualanDao penjualanDao;
    private SesiKasirDao sesiDao;
    private SupplierDao supplierDao;
    private ProdukDao produkDao;
    private AuditLogDao auditLogDao;
    private LaporanDao laporanDao;

    @org.junit.jupiter.api.BeforeEach
    void siapkanDao() {
        pembelianDao = new PembelianDao(conn);
        penjualanDao = new PenjualanDao(conn);
        sesiDao = new SesiKasirDao(conn);
        supplierDao = new SupplierDao(conn);
        produkDao = new ProdukDao(conn);
        auditLogDao = new AuditLogDao(conn);
        laporanDao = new LaporanDao(conn);
    }

    private long kategoriId;

    private long buatKategori() throws SQLException {
        try (var ps = conn.prepareStatement("INSERT INTO kategori_produk (nama, urutan, aktif) VALUES ('Snack', 1, 1)")) {
            ps.executeUpdate();
        }
        try (var rs = conn.prepareStatement("SELECT id FROM kategori_produk").executeQuery()) {
            rs.next();
            return rs.getLong(1);
        }
    }

    private long buatProduk(String nama, long harga, long hpp) throws SQLException {
        if (kategoriId == 0) {
            kategoriId = buatKategori();
        }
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
        SesiKasir s = new SesiKasir();
        s.setDibukaOlehUserId(2);
        s.setMulai(mulai);
        s.setModalAwal(30_000_000);
        return sesiDao.buka(s);
    }

    private void jual(long sesiId, long produkId, int qty, long harga, long hpp, String waktu, boolean voidIni) {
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
        d.setNamaProdukSnapshot("P");
        d.setQtyPcs(qty);
        d.setHargaJualSatuan(harga);
        d.setSubtotal(qty * harga);
        d.setHppSatuanSnapshot(hpp);
        penjualanDao.insertDetail(d);
        if (voidIni) {
            penjualanDao.setVoid(id, 1, "uji", waktu);
        }
    }

    @Test
    void labaRugiMengabaikanTransaksiVoid() throws SQLException {
        long sesi = sesiBaru("2026-12-01 08:00:00");
        long p = buatProduk("Roma", 900_000, 680_000);
        jual(sesi, p, 2, 900_000, 680_000, "2026-12-01 10:00:00", false);
        jual(sesi, p, 5, 900_000, 680_000, "2026-12-01 11:00:00", true); // VOID — dikecualikan

        LaporanDao.LabaRugiRow row = laporanDao.labaRugi("2026-12-01", "2026-12-01");
        assertEquals(1_800_000, row.omzet());
        assertEquals(1_360_000, row.hpp());
        assertEquals(1, row.jumlahTransaksi());
    }

    @Test
    void omzetHarianDanLabaKategori() throws SQLException {
        long sesi = sesiBaru("2026-12-01 08:00:00");
        long p = buatProduk("SnackX", 1_000_000, 400_000);
        jual(sesi, p, 2, 1_000_000, 400_000, "2026-12-01 10:00:00", false);
        jual(sesi, p, 1, 1_000_000, 400_000, "2026-12-02 10:00:00", false);

        List<LaporanDao.OmzetHarian> omzet = laporanDao.omzetHarian("2026-12-01", "2026-12-02");
        assertEquals(2, omzet.size());
        assertEquals(2_000_000, omzet.get(0).omzet());
        assertEquals(1_000_000, omzet.get(1).omzet());

        List<LaporanDao.LabaKategori> perKategori = laporanDao.labaPerKategori("2026-12-01", "2026-12-02");
        assertEquals(1, perKategori.size());
        assertEquals("Snack", perKategori.get(0).kategori());
        assertEquals(1_800_000, perKategori.get(0).laba());
    }

    @Test
    void rekapPembelianDanValuasi() throws SQLException {
        Supplier s = new Supplier();
        s.setNama("PT Grosir Uji");
        s.setAktif(true);
        long supplierId = supplierDao.insert(s);

        Pembelian p = new Pembelian();
        p.setSupplierId(supplierId);
        p.setUserId(2);
        p.setTanggal("2026-12-01");
        p.setNomorNota("INV-UJI-1");
        p.setMetodeBayar("TUNAI");
        p.setTotalBayar(1_000_000);
        long pembelianId = pembelianDao.insert(p);
        PembelianDetail d = new PembelianDetail();
        d.setPembelianId(pembelianId);
        d.setProdukId(buatProduk("Aqua", 400_000, 250_000));
        d.setSatuan("PCS");
        d.setQtyPcs(10);
        d.setHargaBeliPerPcs(100_000);
        d.setDiskon(0);
        d.setSubtotal(1_000_000);
        pembelianDao.insertDetail(d);

        List<LaporanDao.RekapNota> rekap = laporanDao.rekapPembelian("2026-12-01", "2026-12-31");
        assertEquals(1, rekap.size());
        assertEquals("INV-UJI-1", rekap.get(0).nomorNota());
        assertEquals(10, rekap.get(0).totalPcs());
        assertEquals(1, rekap.get(0).jumlahItem());

        // 1 produk × stok 100 pcs × hpp 250.000 sen = 25.000.000 sen
        assertEquals(25_000_000L, laporanDao.valuasiPersediaan());
    }

    @Test
    void stokKedaluwarsaDanAuditOpname() throws SQLException {
        long p = buatProduk("Hampir Basi", 100_000, 50_000);
        try (var ps = conn.prepareStatement("UPDATE produk SET tanggal_expired = ? WHERE id = ?")) {
            ps.setString(1, "2026-12-10");
            ps.setLong(2, p);
            ps.executeUpdate();
        }
        List<LaporanDao.StokKedaluwarsa> hasil = laporanDao.stokKedaluwarsa("2026-12-31");
        assertEquals(1, hasil.size());
        assertEquals("Hampir Basi", hasil.get(0).nama());

        com.sikasir.stok.model.AuditLog log = new com.sikasir.stok.model.AuditLog();
        log.setWaktu("2026-12-02 10:00:00");
        log.setUserId(1L);
        log.setAksi("STOCK_OPNAME");
        log.setEntitas("produk");
        log.setEntitasId(p);
        log.setDetail("{\"nilai_kerugian_sen\":750000}");
        auditLogDao.insert(log);

        List<String> details = laporanDao.detailOpname("2026-12-01", "2026-12-31");
        assertEquals(1, details.size());
        assertTrue(details.get(0).contains("\"nilai_kerugian_sen\":750000"));
    }
}
