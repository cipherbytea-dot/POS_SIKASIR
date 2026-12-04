package com.sikasir.stok.db;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Set;

import com.sikasir.stok.util.HashUtil;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SkemaTest {

    private Connection conn;

    @BeforeEach
    void siapkan() {
        conn = Koneksi.buka("jdbc:sqlite::memory:");
    }

    @AfterEach
    void bersihkan() throws Exception {
        conn.close();
    }

    @Test
    @DisplayName("Bootstrap membuat seluruh 10 tabel inti + pelengkap")
    void bootstrapMembuatSeluruhTabel() throws SQLException {
        Skema.inisialisasi(conn);
        Set<String> tabel = new HashSet<>();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT name FROM sqlite_master WHERE type = 'table'")) {
            while (rs.next()) {
                tabel.add(rs.getString(1));
            }
        }
        Set<String> diharapkan = Set.of("users", "kategori_produk", "produk", "supplier",
                "sesi_kasir", "pembelian", "pembelian_detail", "penjualan", "penjualan_detail", "audit_log");
        for (String t : diharapkan) {
            assertTrue(tabel.contains(t), "Tabel hilang: " + t);
        }
    }

    @Test
    @DisplayName("Dua PRAGMA wajib aktif pada setiap koneksi")
    void pragmaWajibAktif() throws SQLException {
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery("PRAGMA foreign_keys")) {
            assertTrue(rs.next());
            assertEquals(1, rs.getInt(1));
        }
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery("PRAGMA busy_timeout")) {
            assertTrue(rs.next());
            assertEquals(5000, rs.getInt(1));
        }
    }

    @Test
    @DisplayName("Seed hanya pada DB baru: dua akun, kredensial sesuai kontrak")
    void seedHanyaSaatBaru() throws SQLException {
        Skema.inisialisasi(conn);
        assertEquals(2, hitungUser());

        // pemilik: password + PIN ter-hash PBKDF2, bukan plaintext
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT password_hash, pin_hash, role FROM users WHERE username = ?")) {
            ps.setString(1, "fulan");
            try (ResultSet rs = ps.executeQuery()) {
                assertTrue(rs.next());
                assertEquals("PEMILIK", rs.getString("role"));
                assertTrue(HashUtil.verifikasi("pemilik123".toCharArray(), rs.getString("password_hash")));
                assertTrue(HashUtil.verifikasi("654321".toCharArray(), rs.getString("pin_hash")));
                assertFalse(rs.getString("password_hash").contains("pemilik123"));
            }
        }
        // kasir: hanya PIN, tanpa password
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT password_hash, pin_hash, role FROM users WHERE username = ?")) {
            ps.setString(1, "syamsu");
            try (ResultSet rs = ps.executeQuery()) {
                assertTrue(rs.next());
                assertEquals("KASIR", rs.getString("role"));
                assertTrue(rs.getString("password_hash") == null);
                assertTrue(HashUtil.verifikasi("123456".toCharArray(), rs.getString("pin_hash")));
            }
        }

        // bootstrap ulang TIDAK menambah akun (seed hanya saat DB baru)
        Skema.inisialisasi(conn);
        assertEquals(2, hitungUser());
    }

    @Test
    @DisplayName("Maksimal satu sesi AKTIF: insert sesi AKTIF kedua ditolak database")
    void maksimalSatuSesiAktif() throws SQLException {
        Skema.inisialisasi(conn);
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO sesi_kasir (dibuka_oleh_user_id, mulai, modal_awal, status) "
                        + "VALUES (?, '2026-12-04 09:00:00', 30000000, 'AKTIF')")) {
            ps.setLong(1, 1);
            assertEquals(1, ps.executeUpdate());
            // sesi AKTIF kedua harus ditolak oleh unique partial index
            assertThrows(SQLException.class, ps::executeUpdate);
        }
    }

    @Test
    @DisplayName("Nilai uang negatif ditolak CHECK constraint")
    void uangNegatifDitolak() throws SQLException {
        Skema.inisialisasi(conn);
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO kategori_produk (nama, urutan, aktif) VALUES ('Uji', 1, 1)")) {
            ps.executeUpdate();
        }
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO produk (nama, kategori_id, harga_jual, stok_pcs, hpp_terkini) "
                        + "VALUES ('Uji', 1, -1, 0, 0)")) {
            assertThrows(SQLException.class, ps::executeUpdate);
        }
    }

    @Test
    @DisplayName("FK yatim ditolak: penjualan dengan sesi_id tidak ada gagal")
    void fkYatimDitolak() throws SQLException {
        Skema.inisialisasi(conn);
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO penjualan (user_id, sesi_id, waktu, total, bayar_tunai, kembalian, metode_bayar, status) "
                        + "VALUES (?, ?, '2026-12-04 10:00:00', 1000, 1000, 0, 'TUNAI', 'LUNAS')")) {
            ps.setLong(1, 1);
            ps.setLong(2, 9999);
            assertThrows(SQLException.class, ps::executeUpdate);
        }
    }

    private long hitungUser() throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM users");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getLong(1) : -1;
        }
    }
}
