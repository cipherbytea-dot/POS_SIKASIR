package com.sikasir.stok.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sikasir.stok.model.Supplier;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SupplierDaoTest extends DukunganDaoTest {

    @Test
    @DisplayName("Insert, cari by kata, ubah, setAktif")
    void siklusHidupSupplier() {
        SupplierDao dao = new SupplierDao(conn);
        Supplier s = new Supplier();
        s.setNama("PT Sumber Snack Nusantara");
        s.setKontakTelepon("0812-3456-7890");
        s.setAlamat("Jakarta");
        s.setAktif(true);
        long id = dao.insert(s);

        assertEquals(1, dao.cari("snack").size());

        s.setId(id);
        s.setKontakTelepon("0812-9999-0000");
        dao.ubah(s);
        assertEquals("0812-9999-0000", dao.cariId(id).orElseThrow().getKontakTelepon());

        dao.setAktif(id, false);
        assertTrue(!dao.cariId(id).orElseThrow().isAktif());
    }
}
