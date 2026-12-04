package com.sikasir.stok.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;

import com.sikasir.stok.model.User;
import com.sikasir.stok.util.HashUtil;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class UserDaoTest extends DukunganDaoTest {

    @Test
    @DisplayName("Seed: fulan (PEMILIK) dan syamsu (KASIR) tersedia")
    void seedTersedia() {
        UserDao dao = new UserDao(conn);
        Optional<User> pemilik = dao.cariUsername("fulan");
        Optional<User> kasir = dao.cariUsername("syamsu");
        assertTrue(pemilik.isPresent());
        assertTrue(kasir.isPresent());
        assertEquals("PEMILIK", pemilik.get().getRole());
        assertEquals("KASIR", kasir.get().getRole());
        assertTrue(HashUtil.verifikasi("123456".toCharArray(), kasir.get().getPinHash()));
    }

    @Test
    @DisplayName("Insert + cariId + cari dengan kata")
    void insertDanCari() {
        UserDao dao = new UserDao(conn);
        User u = new User();
        u.setUsername("budi");
        u.setNamaLengkap("Budi Santoso");
        u.setRole("KASIR");
        u.setPinHash(HashUtil.hash("111222".toCharArray()));
        u.setAktif(true);
        u.setDibuatPada("2026-12-04 09:00:00");
        long id = dao.insert(u);

        assertTrue(dao.cariId(id).isPresent());
        List<User> hasil = dao.cari("budi");
        assertEquals(1, hasil.size());
        assertEquals("budi", hasil.get(0).getUsername());
        assertEquals(3, dao.cari("").size());
    }

    @Test
    @DisplayName("Ganti PIN & sandi mengubah hash; setAktif menonaktifkan")
    void gantiKredensialDanSetAktif() {
        UserDao dao = new UserDao(conn);
        Optional<User> kasir = dao.cariUsername("syamsu");
        long id = kasir.orElseThrow().getId();

        dao.gantiPin(id, HashUtil.hash("999888".toCharArray()));
        assertTrue(HashUtil.verifikasi("999888".toCharArray(), dao.cariId(id).orElseThrow().getPinHash()));

        dao.gantiSandi(id, HashUtil.hash("rahasia-baru".toCharArray()));
        assertTrue(HashUtil.verifikasi("rahasia-baru".toCharArray(), dao.cariId(id).orElseThrow().getPasswordHash()));

        dao.setAktif(id, false);
        assertFalse(dao.cariId(id).orElseThrow().isAktif());
    }
}
