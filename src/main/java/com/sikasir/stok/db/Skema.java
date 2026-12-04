package com.sikasir.stok.db;

import com.sikasir.stok.util.HashUtil;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Bootstrap database: menjalankan {@code skema.sql} (DDL idempotent) lalu
 * men-seed dua akun awal HANYA bila tabel users masih kosong (database baru).
 *
 * <p>Kredensial seed hanya untuk database baru/demo — wajib diganti lewat
 * Kelola Pengguna sebelum operasional (lihat README).
 */
public final class Skema {

    private static final String RESOURCE_SKEMA = "/skema.sql";

    // Kredensial seed — didokumentasikan di README; BUKAN untuk produksi sebelum diganti.
    private static final String SEED_PEMILIK_USERNAME = "fulan";
    private static final String SEED_PEMILIK_NAMA = "Pak Fulan";
    private static final char[] SEED_PEMILIK_SANDI = "pemilik123".toCharArray();
    private static final char[] SEED_PEMILIK_PIN = "654321".toCharArray();

    private static final String SEED_KASIR_USERNAME = "syamsu";
    private static final String SEED_KASIR_NAMA = "Syamsu Rizal";
    private static final char[] SEED_KASIR_PIN = "123456".toCharArray();

    private Skema() {
        // kelas utilitas — tidak diinstansiasi
    }

    /** Bootstrap pada database produksi ({@code data/sikasir.db}). */
    public static void inisialisasi() {
        try (Connection koneksi = Koneksi.buka()) {
            inisialisasi(koneksi);
        } catch (SQLException e) {
            throw new DbException("Gagal menutup koneksi setelah bootstrap", e);
        }
    }

    /** Bootstrap pada koneksi tertentu — dipakai pengujian (mis. {@code jdbc:sqlite::memory:}). */
    public static void inisialisasi(Connection koneksi) {
        jalankanDdl(koneksi);
        seedAkunBilaBaru(koneksi);
    }

    private static void jalankanDdl(Connection koneksi) {
        String ddl = buangKomentar(bacaSkema());
        try (Statement st = koneksi.createStatement()) {
            // skema.sql hanya berisi DDL statis tanpa parameter — aman dipecah per titik koma
            for (String pernyataan : ddl.split(";")) {
                String bersih = pernyataan.trim();
                if (bersih.isEmpty()) {
                    continue;
                }
                st.execute(bersih);
            }
        } catch (SQLException e) {
            throw new DbException("Gagal menjalankan skema.sql", e);
        }
    }

    /**
     * Membuang komentar {@code --} per baris sebelum pemecahan per titik koma.
     * Aman untuk skema ini karena tidak ada literal string yang mengandung {@code --}.
     */
    private static String buangKomentar(String ddl) {
        StringBuilder sb = new StringBuilder(ddl.length());
        for (String baris : ddl.split("\\R")) {
            int indeksKomentar = baris.indexOf("--");
            sb.append(indeksKomentar >= 0 ? baris.substring(0, indeksKomentar) : baris);
            sb.append('\n');
        }
        return sb.toString();
    }

    private static String bacaSkema() {
        try (InputStream in = Skema.class.getResourceAsStream(RESOURCE_SKEMA)) {
            if (in == null) {
                throw new DbException(RESOURCE_SKEMA + " tidak ditemukan di classpath");
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new DbException("Gagal membaca " + RESOURCE_SKEMA, e);
        }
    }

    private static void seedAkunBilaBaru(Connection koneksi) {
        if (hitungUser(koneksi) > 0) {
            return; // bukan database baru — jangan menyentuh data yang ada
        }
        Tx.jalan(koneksi, k -> {
            insertUser(k, SEED_PEMILIK_USERNAME, SEED_PEMILIK_NAMA, "PEMILIK",
                    HashUtil.hash(SEED_PEMILIK_SANDI), HashUtil.hash(SEED_PEMILIK_PIN));
            insertUser(k, SEED_KASIR_USERNAME, SEED_KASIR_NAMA, "KASIR", null,
                    HashUtil.hash(SEED_KASIR_PIN));
            return null;
        });
    }

    private static long hitungUser(Connection koneksi) {
        // SELECT COUNT(*) tanpa parameter — tetap lewat PreparedStatement (aturan: createStatement hanya untuk PRAGMA & DDL)
        String sql = "SELECT COUNT(*) FROM users";
        try (PreparedStatement ps = koneksi.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0;
        } catch (SQLException e) {
            throw new DbException("Gagal menghitung jumlah user untuk keputusan seed", e);
        }
    }

    private static void insertUser(Connection koneksi, String username, String namaLengkap,
                                   String role, String passwordHash, String pinHash) throws SQLException {
        String sql = "INSERT INTO users (username, nama_lengkap, role, password_hash, pin_hash, aktif, dibuat_pada) "
                + "VALUES (?, ?, ?, ?, ?, 1, datetime('now', 'localtime'))";
        try (PreparedStatement ps = koneksi.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, namaLengkap);
            ps.setString(3, role);
            if (passwordHash == null) {
                ps.setNull(4, java.sql.Types.VARCHAR);
            } else {
                ps.setString(4, passwordHash);
            }
            ps.setString(5, pinHash);
            ps.executeUpdate();
        }
    }
}
