package com.sikasir.stok.db;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TxTest {

    private Connection conn;

    @BeforeEach
    void siapkan() {
        conn = Koneksi.buka("jdbc:sqlite::memory:");
        Skema.inisialisasi(conn);
    }

    @AfterEach
    void bersihkan() throws Exception {
        conn.close();
    }

    @Test
    @DisplayName("Commit: perubahan terlihat setelah Tx.jalan sukses")
    void commitTersimpan() {
        Tx.jalan(conn, k -> {
            insertKategori(k, "Minuman");
            return null;
        });
        assertEquals(1, hitungKategori("Minuman"));
    }

    @Test
    @DisplayName("Rollback: RuntimeException dari lambda dilempar apa adanya, tanpa baris setengah jadi")
    void rollbackBersih() {
        assertThrows(IllegalStateException.class, () -> Tx.jalan(conn, k -> {
            insertKategori(k, "Minuman");
            throw new IllegalStateException("simulasi gagal di tengah transaksi");
        }));
        assertEquals(0, hitungKategori("Minuman"));
    }

    @Test
    @DisplayName("Rollback juga berlaku untuk SQLException dari dalam pekerjaan")
    void rollbackPadaSqlException() {
        assertThrows(DbException.class, () -> Tx.jalan(conn, k -> {
            insertKategori(k, "Snack");
            try (PreparedStatement ps = k.prepareStatement(
                    "INSERT INTO kategori_produk (nama, urutan, aktif) VALUES ('Snack', 1, 1)")) {
                ps.executeUpdate(); // melanggar UNIQUE(nama)
            }
            return null;
        }));
        assertEquals(0, hitungKategori("Snack"));
    }

    private void insertKategori(Connection k, String nama) throws SQLException {
        try (PreparedStatement ps = k.prepareStatement(
                "INSERT INTO kategori_produk (nama, warna_hex, urutan, aktif) VALUES (?, '#000000', 1, 1)")) {
            ps.setString(1, nama);
            ps.executeUpdate();
        }
    }

    private long hitungKategori(String nama) {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT COUNT(*) FROM kategori_produk WHERE nama = ?")) {
            ps.setString(1, nama);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : -1;
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    @Test
    @DisplayName("PRAGMA foreign_keys kembali aktif setelah transaksi selesai")
    void koneksiTetapSehatSetelahTx() throws SQLException {
        Tx.jalan(conn, k -> null);
        try (PreparedStatement ps = conn.prepareStatement("PRAGMA foreign_keys");
             ResultSet rs = ps.executeQuery()) {
            assertTrue(rs.next());
            assertEquals(1, rs.getInt(1));
        }
    }
}
