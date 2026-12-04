package com.sikasir.stok.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import com.sikasir.stok.model.SesiKasir;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SesiKasirDaoTest extends DukunganDaoTest {

    @Test
    @DisplayName("Buka → sesi AKTIF terbaca; tutup → status TUTUP dan sesiAktif kosong")
    void bukaDanTutupSesi() {
        long kasirId = new UserDao(conn).cariUsername("syamsu").orElseThrow().getId();
        SesiKasirDao dao = new SesiKasirDao(conn);

        assertTrue(dao.sesiAktif().isEmpty());

        SesiKasir sesi = new SesiKasir();
        sesi.setDibukaOlehUserId(kasirId);
        sesi.setMulai("2026-12-04 08:00:00");
        sesi.setModalAwal(30_000_000); // Rp 300.000
        long sesiId = dao.buka(sesi);

        Optional<SesiKasir> aktif = dao.sesiAktif();
        assertTrue(aktif.isPresent());
        assertEquals(sesiId, aktif.get().getId());
        assertEquals(30_000_000, aktif.get().getModalAwal());

        assertTrue(dao.tutup(sesiId, 128_800_000, -1_200_000, "Uang receh kurang Rp 12.000",
                kasirId, "2026-12-04 21:00:00"));
        assertTrue(dao.sesiAktif().isEmpty());
        assertEquals("TUTUP", dao.cariId(sesiId).orElseThrow().getStatus());

        // Sesi yang sudah TUTUP tidak bisa ditutup dua kali
        assertFalse(dao.tutup(sesiId, 0, 0, null, kasirId, "2026-12-04 22:00:00"));
    }

    @Test
    @DisplayName("Penyesuaian void lintas sesi menambah nilai pada sesi AKTIF")
    void penyesuaianVoid() {
        long kasirId = new UserDao(conn).cariUsername("syamsu").orElseThrow().getId();
        SesiKasirDao dao = new SesiKasirDao(conn);

        SesiKasir sesi = new SesiKasir();
        sesi.setDibukaOlehUserId(kasirId);
        sesi.setMulai("2026-12-04 08:00:00");
        sesi.setModalAwal(30_000_000);
        long sesiId = dao.buka(sesi);

        assertTrue(dao.tambahPenyesuaianVoid(sesiId, 1_800_000));
        assertTrue(dao.tambahPenyesuaianVoid(sesiId, 200_000));
        assertEquals(2_000_000, dao.cariId(sesiId).orElseThrow().getPenyesuaianVoid());
        assertEquals(1, dao.riwayat(10).size());
    }
}
