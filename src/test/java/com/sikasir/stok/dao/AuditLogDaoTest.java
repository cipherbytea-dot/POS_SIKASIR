package com.sikasir.stok.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;

import com.sikasir.stok.model.AuditLog;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AuditLogDaoTest extends DukunganDaoTest {

    @Test
    @DisplayName("Insert dan baca terbaru; entitas null diperbolehkan")
    void insertDanTerbaru() {
        long kasirId = new UserDao(conn).cariUsername("syamsu").orElseThrow().getId();
        AuditLogDao dao = new AuditLogDao(conn);

        AuditLog a = new AuditLog();
        a.setWaktu("2026-12-04 09:00:00");
        a.setUserId(kasirId);
        a.setAksi("STOCK_OPNAME");
        a.setEntitas("produk");
        a.setEntitasId(1L);
        a.setDetail("{\"selisih_pcs\":-5}");
        dao.insert(a);

        AuditLog b = new AuditLog();
        b.setWaktu("2026-12-04 09:05:00");
        b.setUserId(null);
        b.setAksi("LOGIN_GAGAL");
        b.setDetail("username tidak dikenal");
        dao.insert(b);

        List<AuditLog> terbaru = dao.terbaru(10);
        assertEquals(2, terbaru.size());
        assertEquals("LOGIN_GAGAL", terbaru.get(0).getAksi()); // terbaru dulu
        assertNull(terbaru.get(0).getUserId());
        assertEquals("STOCK_OPNAME", terbaru.get(1).getAksi());
    }
}
