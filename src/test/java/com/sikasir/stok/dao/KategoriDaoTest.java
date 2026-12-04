package com.sikasir.stok.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sikasir.stok.model.Kategori;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class KategoriDaoTest extends DukunganDaoTest {

    @Test
    @DisplayName("Insert dan baca kembali kategori")
    void insertDanBaca() {
        KategoriDao dao = new KategoriDao(conn);
        Kategori k = new Kategori();
        k.setNama("Minuman");
        k.setWarnaHex("#1B61C9");
        k.setUrutan(1);
        k.setAktif(true);
        long id = dao.insert(k);

        Kategori terbaca = dao.cariId(id).orElseThrow();
        assertEquals("Minuman", terbaca.getNama());
        assertEquals("#1B61C9", terbaca.getWarnaHex());
        assertTrue(terbaca.isAktif());
    }

    @Test
    @DisplayName("setAktif menonaktifkan; daftar aktif tidak lagi memuat kategori tersebut")
    void nonaktifkanSembunyiDariDaftarAktif() {
        KategoriDao dao = new KategoriDao(conn);
        Kategori k = new Kategori();
        k.setNama("Snack");
        k.setWarnaHex("#F59E0B");
        k.setUrutan(2);
        k.setAktif(true);
        long id = dao.insert(k);

        dao.setAktif(id, false);

        assertFalse(dao.cariId(id).orElseThrow().isAktif());
        assertTrue(dao.aktif().stream().noneMatch(x -> x.getId() == id));
        assertEquals(1, dao.semua().size());
    }
}
