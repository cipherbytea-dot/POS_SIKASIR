package com.sikasir.stok.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sikasir.stok.model.Kategori;
import com.sikasir.stok.model.Penjualan;
import com.sikasir.stok.model.PenjualanDetail;
import com.sikasir.stok.model.Produk;
import com.sikasir.stok.model.SesiKasir;
import com.sikasir.stok.model.User;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PenjualanDaoTest extends DukunganDaoTest {

    private long bukaSesi(long userId) {
        SesiKasir sesi = new SesiKasir();
        sesi.setDibukaOlehUserId(userId);
        sesi.setMulai("2026-12-04 09:00:00");
        sesi.setModalAwal(30_000_000); // Rp 300.000
        return new SesiKasirDao(conn).buka(sesi);
    }

    @Test
    @DisplayName("Insert penjualan + detail; baca kembali; void hanya satu kali")
    void insertDanVoid() {
        UserDao userDao = new UserDao(conn);
        long kasirId = userDao.cariUsername("syamsu").orElseThrow().getId();
        long sesiId = bukaSesi(kasirId);

        Kategori kategori = new Kategori();
        kategori.setNama("Minuman");
        kategori.setUrutan(1);
        kategori.setAktif(true);
        long kategoriId = new KategoriDao(conn).insert(kategori);

        Produk produk = new Produk();
        produk.setNama("Aqua 600 ml");
        produk.setKategoriId(kategoriId);
        produk.setHargaJual(400_000);
        produk.setStokPcs(48);
        produk.setRasioKonversi(24);
        produk.setHppTerkini(248_600);
        produk.setStokMinimum(10);
        produk.setAktif(true);
        long produkId = new ProdukDao(conn).insert(produk);

        Penjualan p = new Penjualan();
        p.setUserId(kasirId);
        p.setSesiId(sesiId);
        p.setWaktu("2026-12-04 10:15:00");
        p.setTotal(2_300_000); // Rp 23.000
        p.setBayarTunai(5_000_000); // Rp 50.000
        p.setKembalian(2_700_000); // Rp 27.000
        p.setMetodeBayar("TUNAI");
        p.setStatus("LUNAS");
        PenjualanDao dao = new PenjualanDao(conn);
        long penjualanId = dao.insert(p);

        PenjualanDetail d = new PenjualanDetail();
        d.setPenjualanId(penjualanId);
        d.setProdukId(produkId);
        d.setNamaProdukSnapshot("Aqua 600 ml");
        d.setQtyPcs(2);
        d.setHargaJualSatuan(400_000);
        d.setSubtotal(800_000);
        d.setHppSatuanSnapshot(248_600);
        dao.insertDetail(d);

        assertEquals(1, dao.detailUntuk(penjualanId).size());
        assertEquals(1, dao.perSesi(sesiId).size());

        // void pertama berhasil; void kedua ditolak (status sudah VOID)
        assertTrue(dao.setVoid(penjualanId, kasirId, "Salah input", "2026-12-04 11:00:00"));
        assertFalse(dao.setVoid(penjualanId, kasirId, "Void dobel", "2026-12-04 11:05:00"));
        assertEquals("VOID", dao.cariId(penjualanId).orElseThrow().getStatus());
    }
}
