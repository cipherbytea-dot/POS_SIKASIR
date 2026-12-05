package com.sikasir.stok.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.sikasir.stok.db.DbException;

/**
 * Helper internal paket dao: membungkus pola PreparedStatement yang berulang.
 * Bukan API publik; seluruh SQL tetap berada di kelas DAO masing-masing.
 */
final class Sqls {

    private Sqls() {
        // kelas utilitas paket — tidak diinstansiasi
    }

    @FunctionalInterface
    interface Pengisi {
        void isi(PreparedStatement ps) throws SQLException;
    }

    /** Perintah tanpa hasil (DDL/maintenance seperti VACUUM). Bukan untuk query data biasa. */
    static void exec(Connection conn, String sql, String namaOperasi) {
        try (java.sql.Statement st = conn.createStatement()) {
            st.execute(sql);
        } catch (java.sql.SQLException e) {
            throw new com.sikasir.stok.db.DbException("Gagal " + namaOperasi + ": " + e.getMessage(), e);
        }
    }

    /**
     * Membuat pola LIKE aman dari wildcard pengguna: {@code %}, {@code _} dan {@code \}
     * di-escape dengan backslash, lalu dibungkus {@code %...%}.
     * WAJIB dipakai bersama klausa {@code ESCAPE '\'}.
     */
    static String polaCari(String kata) {
        String bersih = kata == null ? "" : kata.trim();
        StringBuilder sb = new StringBuilder(bersih.length() + 2).append('%');
        for (int i = 0; i < bersih.length(); i++) {
            char c = bersih.charAt(i);
            if (c == '\\' || c == '%' || c == '_') {
                sb.append('\\');
            }
            sb.append(c);
        }
        return sb.append('%').toString();
    }

    /** getLong yang mengembalikan null (bukan 0) saat kolom NULL. */
    static Long longOrNull(ResultSet rs, String kolom) throws SQLException {
        long nilai = rs.getLong(kolom);
        return rs.wasNull() ? null : nilai;
    }

    /** getInt yang mengembalikan null (bukan 0) saat kolom NULL. */
    static Integer intOrNull(ResultSet rs, String kolom) throws SQLException {
        int nilai = rs.getInt(kolom);
        return rs.wasNull() ? null : nilai;
    }

    @FunctionalInterface
    interface Pemeta<T> {
        T baca(ResultSet rs) throws SQLException;
    }

    static long insertReturningId(Connection conn, String sql, Pengisi pengisi, String namaOperasi) {
        try (PreparedStatement ps = conn.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            pengisi.isi(ps);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getLong(1);
                }
                throw new DbException("Gagal membaca id setelah " + namaOperasi, null);
            }
        } catch (SQLException e) {
            throw new DbException("Gagal " + namaOperasi + ": " + e.getMessage(), e);
        }
    }

    static int update(Connection conn, String sql, Pengisi pengisi, String namaOperasi) {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            pengisi.isi(ps);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new DbException("Gagal " + namaOperasi + ": " + e.getMessage(), e);
        }
    }

    static <T> Optional<T> queryOne(Connection conn, String sql, Pengisi pengisi,
                                    Pemeta<T> pemeta, String namaOperasi) {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            pengisi.isi(ps);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(pemeta.baca(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DbException("Gagal " + namaOperasi + ": " + e.getMessage(), e);
        }
    }

    static <T> List<T> query(Connection conn, String sql, Pengisi pengisi,
                             Pemeta<T> pemeta, String namaOperasi) {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            pengisi.isi(ps);
            try (ResultSet rs = ps.executeQuery()) {
                List<T> hasil = new ArrayList<>();
                while (rs.next()) {
                    hasil.add(pemeta.baca(rs));
                }
                return hasil;
            }
        } catch (SQLException e) {
            throw new DbException("Gagal " + namaOperasi + ": " + e.getMessage(), e);
        }
    }
}
