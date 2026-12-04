package com.sikasir.stok.db;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Satu-satunya pembuka koneksi SQLite.
 *
 * <p>Setiap koneksi WAJIB membawa dua PRAGMA: {@code foreign_keys = ON} dan
 * {@code busy_timeout = 5000} — tanpa keduanya seluruh {@code ON DELETE RESTRICT}
 * hanyalah ilusi dan tulis concurrent bisa langsung gagal.
 */
public final class Koneksi {

    private static final String PATH_DB = "data/sikasir.db";
    private static final String URL_BAWAAN = "jdbc:sqlite:" + PATH_DB;

    private Koneksi() {
        // kelas utilitas — tidak diinstansiasi
    }

    /** Koneksi ke database produksi ({@code data/sikasir.db}); folder dibuat bila belum ada. */
    public static Connection buka() {
        try {
            Files.createDirectories(Path.of("data"));
        } catch (IOException e) {
            throw new DbException("Gagal menyiapkan folder data/", e);
        }
        return buka(URL_BAWAAN);
    }

    /**
     * Koneksi ke URL JDBC tertentu — dipakai pengujian (mis. {@code jdbc:sqlite::memory:}).
     * PRAGMA wajib tetap dipasang; tidak ada jalan pintas di luar metode ini.
     */
    public static Connection buka(String jdbcUrl) {
        try {
            Connection conn = DriverManager.getConnection(jdbcUrl);
            try (Statement st = conn.createStatement()) {
                st.execute("PRAGMA foreign_keys = ON");
                st.execute("PRAGMA busy_timeout = 5000");
            }
            return conn;
        } catch (SQLException e) {
            throw new DbException("Gagal membuka koneksi SQLite: " + jdbcUrl, e);
        }
    }
}
