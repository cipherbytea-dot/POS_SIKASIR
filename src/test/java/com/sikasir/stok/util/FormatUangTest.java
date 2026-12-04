package com.sikasir.stok.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class FormatUangTest {

    @Test
    @DisplayName("Format tampilan rupiah id-ID")
    void formatTampilan() {
        assertEquals("Rp 0", FormatUang.format(0));
        assertEquals("Rp 12.000", FormatUang.format(1_200_000));
        assertEquals("Rp 2.485.000", FormatUang.format(248_500_000));
        assertEquals("-Rp 12.000", FormatUang.format(-1_200_000));
        assertEquals("Rp 1.234,56", FormatUang.format(123_456));
    }

    @Test
    @DisplayName("Pembagian sen mengikuti patokan kontrak (HPP moving average)")
    void bagiSenPatokanKontrak() {
        // (12 x Rp 2.400) + (72 x Rp 2.500) = Rp 208.800; / 84 = Rp 2.485,714285 -> 248.571 sen
        assertEquals(248_571, FormatUang.bagiSen(20_880_000, 84));
        // Pembelian 95.000 / rasio 24 -> Rp 3.958,3333 -> 395.833 sen
        assertEquals(395_833, FormatUang.bagiSen(9_500_000, 24));
    }

    @Test
    @DisplayName("Pembulatan HALF_UP pada batas ,5 rupiah")
    void pembulatanHalfUp() {
        // 0,01 rupiah / 2 = 0,005 -> HALF_UP -> 0,01 rupiah = 1 sen
        assertEquals(1, FormatUang.bagiSen(1, 2));
        // 1,00 rupiah / 3 = 0,3333 -> 0,33 rupiah = 33 sen
        assertEquals(33, FormatUang.bagiSen(100, 3));
    }

    @Test
    @DisplayName("Pembagi nol ditolak")
    void pembagiNol() {
        assertThrows(IllegalArgumentException.class, () -> FormatUang.bagiSen(100, 0));
    }
}
