package com.sikasir.stok.dao;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import com.sikasir.stok.model.User;

/** DAO tabel users. Hanya PreparedStatement; tanpa aturan bisnis. */
public class UserDao {

    private final Connection koneksi;

    public UserDao(Connection koneksi) {
        this.koneksi = koneksi;
    }

    public long insert(User u) {
        return Sqls.insertReturningId(koneksi,
                "INSERT INTO users (username, nama_lengkap, role, password_hash, pin_hash, aktif, dibuat_pada) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?)",
                ps -> {
                    ps.setString(1, u.getUsername());
                    ps.setString(2, u.getNamaLengkap());
                    ps.setString(3, u.getRole());
                    if (u.getPasswordHash() == null) {
                        ps.setNull(4, java.sql.Types.VARCHAR);
                    } else {
                        ps.setString(4, u.getPasswordHash());
                    }
                    ps.setString(5, u.getPinHash());
                    ps.setInt(6, u.isAktif() ? 1 : 0);
                    ps.setString(7, u.getDibuatPada());
                },
                "insert users");
    }

    public Optional<User> cariUsername(String username) {
        return Sqls.queryOne(koneksi, "SELECT * FROM users WHERE username = ?",
                ps -> ps.setString(1, username), UserDao::dariResultSet, "mencari user by username");
    }

    public Optional<User> cariId(long id) {
        return Sqls.queryOne(koneksi, "SELECT * FROM users WHERE id = ?",
                ps -> ps.setLong(1, id), UserDao::dariResultSet, "mencari user by id");
    }

    /** Jumlah pengguna aktif dengan peran tertentu — untuk guard "PEMILIK aktif terakhir". */
    public int hitungRoleAktif(String role) {
        return Sqls.queryOne(koneksi, "SELECT COUNT(*) FROM users WHERE role = ? AND aktif = 1",
                ps -> ps.setString(1, role), rs -> rs.getInt(1), "menghitung pengguna peran aktif").orElse(0);
    }

    /** Pencarian untuk halaman Kelola Pengguna; kata kosong mengembalikan semua. */
    public List<User> cari(String kata) {
        String like = Sqls.polaCari(kata);
        return Sqls.query(koneksi,
                "SELECT * FROM users WHERE username LIKE ? ESCAPE '\\' OR nama_lengkap LIKE ? ESCAPE '\\' ORDER BY nama_lengkap",
                ps -> {
                    ps.setString(1, like);
                    ps.setString(2, like);
                },
                UserDao::dariResultSet, "mencari daftar users");
    }

    public void gantiSandi(long id, String passwordHashBaru) {
        Sqls.update(koneksi, "UPDATE users SET password_hash = ? WHERE id = ?",
                ps -> { ps.setString(1, passwordHashBaru); ps.setLong(2, id); },
                "mengganti sandi user");
    }

    /** Hanya mengubah nama lengkap; username, peran, dan hash tidak tersentuh. */
    public void ubahNamaLengkap(long id, String namaLengkap) {
        Sqls.update(koneksi, "UPDATE users SET nama_lengkap = ? WHERE id = ?",
                ps -> { ps.setString(1, namaLengkap); ps.setLong(2, id); },
                "mengubah nama lengkap user");
    }

    public void gantiPin(long id, String pinHashBaru) {
        Sqls.update(koneksi, "UPDATE users SET pin_hash = ? WHERE id = ?",
                ps -> { ps.setString(1, pinHashBaru); ps.setLong(2, id); },
                "mengganti PIN user");
    }

    public void setAktif(long id, boolean aktif) {
        Sqls.update(koneksi, "UPDATE users SET aktif = ? WHERE id = ?",
                ps -> { ps.setInt(1, aktif ? 1 : 0); ps.setLong(2, id); },
                "mengubah status aktif user");
    }

    private static User dariResultSet(ResultSet rs) throws SQLException {
        User u = new User();
        u.setId(rs.getLong("id"));
        u.setUsername(rs.getString("username"));
        u.setNamaLengkap(rs.getString("nama_lengkap"));
        u.setRole(rs.getString("role"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setPinHash(rs.getString("pin_hash"));
        u.setAktif(rs.getInt("aktif") == 1);
        u.setDibuatPada(rs.getString("dibuat_pada"));
        return u;
    }
}
