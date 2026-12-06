package com.sikasir.stok.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sikasir.stok.model.Kategori;
import com.sikasir.stok.model.Produk;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ProdukDaoTest extends DukunganDaoTest {

    private long buatKategori(KategoriDao dao, String nama) {
        Kategori k = new Kategori();
        k.setNama(nama);
        k.setUrutan(1);
        k.setAktif(true);
        return dao.insert(k);
    }

    private Produk contohProduk(long kategoriId, String nama, int stok) {
        Produk p = new Produk();
        p.setNama(nama);
        p.setKategoriId(kategoriId);
        p.setHargaJual(400_000); // sen = Rp 4.000
        p.setStokPcs(stok);
        p.setRasioKonversi(24);
        p.setHppTerkini(248_600);
        p.setStokMinimum(10);
        p.setAktif(true);
        return p;
    }

    @Test
    @DisplayName("Insert + cariId mengembalikan snapshot kolom dengan benar")
    void insertDanBaca() {
        KategoriDao kategoriDao = new KategoriDao(conn);
        long kategoriId = buatKategori(kategoriDao, "Minuman");
        ProdukDao dao = new ProdukDao(conn);

        long id = dao.insert(contohProduk(kategoriId, "Aqua Botol 600 ml", 48));

        Produk p = dao.cariId(id).orElseThrow();
        assertEquals("Aqua Botol 600 ml", p.getNama());
        assertEquals(248_600, p.getHppTerkini());
        assertEquals(Integer.valueOf(24), p.getRasioKonversi());
        assertEquals(48, p.getStokPcs());
    }

    @Test
    @DisplayName("kurangiStok dengan stok cukup berhasil dan mengurangi stok")
    void kurangiStokCukup() {
        KategoriDao kategoriDao = new KategoriDao(conn);
        long kategoriId = buatKategori(kategoriDao, "Minuman");
        ProdukDao dao = new ProdukDao(conn);
        long id = dao.insert(contohProduk(kategoriId, "Teh Pucuk", 10));

        assertTrue(dao.kurangiStok(id, 4));
        assertEquals(6, dao.cariId(id).orElseThrow().getStokPcs());
    }

    @Test
    @DisplayName("kurangiStok melebihi stok DITOLAK dan stok tidak berubah (anti stok minus)")
    void kurangiStokBerlebihDitolak() {
        KategoriDao kategoriDao = new KategoriDao(conn);
        long kategoriId = buatKategori(kategoriDao, "Minuman");
        ProdukDao dao = new ProdukDao(conn);
        long id = dao.insert(contohProduk(kategoriId, "Teh Pucuk", 5));

        assertFalse(dao.kurangiStok(id, 6));
        assertEquals(5, dao.cariId(id).orElseThrow().getStokPcs());
    }

    @Test
    @DisplayName("tambahStok menambah; updateHpp memperbarui nilai")
    void tambahStokDanUpdateHpp() {
        KategoriDao kategoriDao = new KategoriDao(conn);
        long kategoriId = buatKategori(kategoriDao, "Sembako");
        ProdukDao dao = new ProdukDao(conn);
        long id = dao.insert(contohProduk(kategoriId, "Beras 5 kg", 9));

        dao.tambahStok(id, 24);
        dao.updateHpp(id, 248_571);

        Produk p = dao.cariId(id).orElseThrow();
        assertEquals(33, p.getStokPcs());
        assertEquals(248_571, p.getHppTerkini());
    }

    @Test
    @DisplayName("cari dengan filter kategori + kata + paging")
    void cariDenganFilterDanPaging() {
        KategoriDao kategoriDao = new KategoriDao(conn);
        long minuman = buatKategori(kategoriDao, "Minuman");
        long snack = buatKategori(kategoriDao, "Snack");
        ProdukDao dao = new ProdukDao(conn);
        dao.insert(contohProduk(minuman, "Aqua 600 ml", 48));
        dao.insert(contohProduk(minuman, "Teh Pucuk Harum", 26));
        dao.insert(contohProduk(snack, "Chitato Sapi Panggang", 0));

        assertEquals(2, dao.cari(null, minuman, 10, 0).size());
        assertEquals(1, dao.cari("chitato", null, 10, 0).size());
        assertEquals(3, dao.hitung(null, null));
        assertEquals(2, dao.hitung(null, minuman));
        assertEquals(2, dao.cari(null, null, 2, 0).size());
    }

    @Test
    @DisplayName("cariAktif/hitungAktif mengecualikan produk nonaktif")
    void cariAktifHanyaProdukAktif() {
        KategoriDao kategoriDao = new KategoriDao(conn);
        long minuman = buatKategori(kategoriDao, "Minuman");
        ProdukDao dao = new ProdukDao(conn);
        long aqua = dao.insert(contohProduk(minuman, "Aqua 600 ml", 48));
        dao.insert(contohProduk(minuman, "Teh Pucuk Harum", 26));
        dao.setAktif(aqua, false);

        assertEquals(2, dao.hitung(null, null));
        assertEquals(1, dao.hitungAktif(null, null));
        assertEquals(1, dao.cariAktif(null, null, 10, 0).size());
        assertEquals("Teh Pucuk Harum", dao.cariAktif(null, null, 10, 0).get(0).getNama());
        assertTrue(dao.cariAktif("Aqua", null, 10, 0).isEmpty());
    }
}
