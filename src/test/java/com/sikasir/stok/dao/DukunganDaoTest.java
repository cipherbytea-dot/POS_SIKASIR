package com.sikasir.stok.dao;

import java.sql.Connection;
import java.sql.SQLException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

import com.sikasir.stok.db.Koneksi;
import com.sikasir.stok.db.Skema;

/** Basis uji DAO: database SQLite in-memory segar + skema + seed per test. */
abstract class DukunganDaoTest {

    protected Connection conn;

    @BeforeEach
    void siapkanBasis() {
        conn = Koneksi.buka("jdbc:sqlite::memory:");
        Skema.inisialisasi(conn);
    }

    @AfterEach
    void tutupBasis() throws SQLException {
        conn.close();
    }
}
