package com.sikasir.stok.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TanggalWaktuTest {

    @Test
    @DisplayName("hariIni berformat YYYY-MM-DD")
    void hariIniFormatIso() {
        assertTrue(TanggalWaktu.hariIni().matches("\\d{4}-\\d{2}-\\d{2}"));
    }

    @Test
    @DisplayName("sekarang berformat YYYY-MM-DD HH:MM:SS")
    void sekarangFormatIso() {
        assertTrue(TanggalWaktu.sekarang().matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}"));
    }

    @Test
    @DisplayName("formatTanggalIndonesia: 2026-11-10 -> 10 Nov 2026")
    void formatTanggalIndonesia() {
        assertEquals("10 Nov 2026", TanggalWaktu.formatTanggalIndonesia("2026-11-10"));
    }

    @Test
    @DisplayName("formatJam: ambil jam:menit saja")
    void formatJamTest() {
        assertEquals("14:32", TanggalWaktu.formatJam("2026-11-10 14:32:05"));
    }

    @Test
    @DisplayName("Input tidak valid dikembalikan apa adanya, bukan exception")
    void inputTidakValid() {
        assertEquals("bukan-tanggal", TanggalWaktu.formatTanggalIndonesia("bukan-tanggal"));
        assertEquals("aneh", TanggalWaktu.formatJam("aneh"));
    }
}
