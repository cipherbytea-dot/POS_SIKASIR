package com.sikasir.stok.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CsvTest {

    @Test
    @DisplayName("Dokumen CSV diawali BOM UTF-8 dan memakai titik koma + CRLF")
    void formatDasar() {
        String csv = Csv.dokumen(List.of("Nama", "Total"), List.of(
                List.of("Aqua", "4000"),
                List.of("Indomie", "3500")));
        assertTrue(csv.startsWith("﻿"));
        assertTrue(csv.contains("\r\n"));
        assertEquals("﻿Nama;Total\r\nAqua;4000\r\nIndomie;3500\r\n", csv);
    }

    @Test
    @DisplayName("Sel mengandung titik koma / kutip / baris baru di-escape sesuai RFC 4180")
    void escapeSel() {
        assertEquals("\"PT A; Tbk\"", Csv.sel("PT A; Tbk"));
        assertEquals("\"dia bilang \"\"hai\"\"\"", Csv.sel("dia bilang \"hai\""));
        assertEquals("biasa", Csv.sel("biasa"));
        assertEquals("", Csv.sel(null));
    }

    @Test
    @DisplayName("Uang: tanpa pemisah ribuan, desimal koma, 2 digit di belakang koma")
    void formatRupiah() {
        assertEquals("0,00", Csv.rupiah(0));
        assertEquals("2485,71", Csv.rupiah(248_571));
        assertEquals("1300000,00", Csv.rupiah(130_000_000));
        assertEquals("-12000,00", Csv.rupiah(-1_200_000));
        assertEquals("12345,60", Csv.rupiah(1_234_560));
    }
}
