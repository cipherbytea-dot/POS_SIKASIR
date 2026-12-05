package com.sikasir.stok.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Test helper internal paket dao: escape wildcard LIKE (PLAN §3.4 #11). */
class SqlsTest {

    @Test
    @DisplayName("Wildcard % di-escape; hasil dibungkus %...% untuk pencarian substring")
    void escapePersen() {
        assertEquals("%100\\%%", Sqls.polaCari("100%"));
    }

    @Test
    @DisplayName("Wildcard _ di-escape")
    void escapeUnderscore() {
        assertEquals("%a\\_b%", Sqls.polaCari("a_b"));
    }

    @Test
    @DisplayName("Backslash di-escape lebih dulu dari wildcard lain")
    void escapeBackslash() {
        assertEquals("%a\\\\%", Sqls.polaCari("a\\"));
    }

    @Test
    @DisplayName("Kata kosong/null menghasilkan pola semua; spasi ditepi dipangkas")
    void kataKosongDanSpasi() {
        assertEquals("%%", Sqls.polaCari(null));
        assertEquals("%%", Sqls.polaCari("   "));
        assertEquals("%Aqua%", Sqls.polaCari("  Aqua  "));
    }
}
