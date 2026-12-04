package com.sikasir.stok.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class HashUtilTest {

    @Test
    @DisplayName("Hash lalu verifikasi mengembalikan true")
    void hashLaluVerifikasi() {
        String tersimpan = HashUtil.hash("rahasia".toCharArray());
        assertTrue(HashUtil.verifikasi("rahasia".toCharArray(), tersimpan));
    }

    @Test
    @DisplayName("Sandi salah ditolak")
    void sandiSalahDitolak() {
        String tersimpan = HashUtil.hash("rahasia".toCharArray());
        assertFalse(HashUtil.verifikasi("bukan-rahasia".toCharArray(), tersimpan));
    }

    @Test
    @DisplayName("Salt acak: dua hash untuk sandi yang sama berbeda")
    void saltUnikPerHash() {
        String a = HashUtil.hash("sama".toCharArray());
        String b = HashUtil.hash("sama".toCharArray());
        assertNotEquals(a, b);
    }

    @Test
    @DisplayName("Format hash memuat algoritma, iterasi, salt, dan hash")
    void formatHashSesuaiKontrak() {
        String tersimpan = HashUtil.hash("x".toCharArray());
        String[] bagian = tersimpan.split("\\$");
        assertEquals(4, bagian.length);
        assertEquals("pbkdf2", bagian[0]);
        assertEquals(String.valueOf(HashUtil.ITERASI_BAWAAN), bagian[1]);
    }

    @Test
    @DisplayName("Hash rusak/berformat salah ditolak tanpa melempar exception")
    void hashRusakDitolak() {
        assertFalse(HashUtil.verifikasi("x".toCharArray(), "bukan-format"));
        assertFalse(HashUtil.verifikasi("x".toCharArray(), null));
        assertFalse(HashUtil.verifikasi("x".toCharArray(), "pbkdf2$abc$%%%$%%%"));
    }
}
