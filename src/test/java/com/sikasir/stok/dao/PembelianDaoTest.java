package com.sikasir.stok.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import com.sikasir.stok.model.Kategori;
import com.sikasir.stok.model.Pembelian;
import com.sikasir.stok.model.PembelianDetail;
import com.sikasir.stok.model.Produk;
import com.sikasir.stok.model.Supplier;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PembelianDaoTest extends DukunganDaoTest {

    @Test
    @DisplayName("Insert header + detail, baca kembali dengan benar")
    void insertDanBacaKembali() {
        UserDao userDao = new UserDao(conn);
        long kasirId = userDao.cariUsername("syamsu").orElseThrow().getId();

        Kategori kategori = new Kategori();
        kategori.setNama("Minuman");
        kategori.setUrutan(1);
        kategori.setAktif(true);
        long kategoriId = new KategoriDao(conn).insert(kategori);

        Produk produk = new Produk();
        produk.setNama("Aqua 600 ml");
        produk.setKategoriId(kategoriId);
        produk.setHargaJual(400_000);
        produk.setStokPcs(0);
        produk.setRasioKonversi(24);
        produk.setHppTerkini(0);
        produk.setStokMinimum(10);
        produk.setAktif(true);
        long produkId = new ProdukDao(conn).insert(produk);

        Supplier supplier = new Supplier();
        supplier.setNama("PT Sumber Snack Nusantara");
        supplier.setAktif(true);
        long supplierId = new SupplierDao(conn).insert(supplier);

        Pembelian p = new Pembelian();
        p.setSupplierId(supplierId);
        p.setUserId(kasirId);
        p.setTanggal("2026-12-04");
        p.setNomorNota("INV-2026-0452");
        p.setMetodeBayar("TUNAI");
        p.setTotalBayar(6_000_000);
        long pembelianId = new PembelianDao(conn).insert(p);

        PembelianDetail d = new PembelianDetail();
        d.setPembelianId(pembelianId);
        d.setProdukId(produkId);
        d.setSatuan("DUS");
        d.setQtyDus(3);
        d.setRasioTerpakai(24);
        d.setQtyPcs(72);
        d.setHargaBeliPerDus(6_000_000L);
        d.setHargaBeliPerPcs(250_000); // 60.000/24 = 2.500 -> 250.000 sen
        d.setDiskon(0);
        d.setSubtotal(18_000_000L); // 3 dus x Rp 60.000... lihat catatan patokan sen di bawah
        PembelianDao dao = new PembelianDao(conn);
        dao.insertDetail(d);

        assertEquals(1, dao.detailUntuk(pembelianId).size());
        PembelianDetail terbaca = dao.detailUntuk(pembelianId).get(0);
        assertEquals(Integer.valueOf(24), terbaca.getRasioTerpakai());
        assertEquals(72, terbaca.getQtyPcs());
        assertEquals(6_000_000L, dao.cariId(pembelianId).orElseThrow().getTotalBayar());

        List<Pembelian> terbaru = dao.terbaru(10);
        assertEquals(1, terbaru.size());
        assertEquals("INV-2026-0452", terbaru.get(0).getNomorNota());
    }
}
