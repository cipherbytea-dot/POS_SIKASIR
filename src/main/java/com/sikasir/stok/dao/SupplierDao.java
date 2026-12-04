package com.sikasir.stok.dao;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import com.sikasir.stok.model.Supplier;

/** DAO tabel supplier. Hanya PreparedStatement; tanpa aturan bisnis. */
public class SupplierDao {

    private final Connection koneksi;

    public SupplierDao(Connection koneksi) {
        this.koneksi = koneksi;
    }

    public long insert(Supplier s) {
        return Sqls.insertReturningId(koneksi,
                "INSERT INTO supplier (nama, kontak_telepon, alamat, catatan, aktif) VALUES (?, ?, ?, ?, ?)",
                ps -> {
                    ps.setString(1, s.getNama());
                    ps.setString(2, s.getKontakTelepon());
                    ps.setString(3, s.getAlamat());
                    ps.setString(4, s.getCatatan());
                    ps.setInt(5, s.isAktif() ? 1 : 0);
                },
                "insert supplier");
    }

    public Optional<Supplier> cariId(long id) {
        return Sqls.queryOne(koneksi, "SELECT * FROM supplier WHERE id = ?",
                ps -> ps.setLong(1, id), SupplierDao::dariResultSet, "mencari supplier by id");
    }

    /** Cari persis berdasarkan nama (case-insensitive) — untuk validasi duplikat nama. */
    public Optional<Supplier> cariNama(String nama) {
        return Sqls.queryOne(koneksi, "SELECT * FROM supplier WHERE LOWER(nama) = LOWER(?)",
                ps -> ps.setString(1, nama), SupplierDao::dariResultSet, "mencari supplier by nama");
    }

    /** Kata kosong/blank mengembalikan seluruh supplier. */
    public List<Supplier> cari(String kata) {
        String like = Sqls.polaCari(kata);
        return Sqls.query(koneksi,
                "SELECT * FROM supplier WHERE nama LIKE ? ESCAPE '\\' OR kontak_telepon LIKE ? ESCAPE '\\' ORDER BY nama",
                ps -> { ps.setString(1, like); ps.setString(2, like); },
                SupplierDao::dariResultSet, "mencari supplier");
    }

    public void ubah(Supplier s) {
        Sqls.update(koneksi,
                "UPDATE supplier SET nama = ?, kontak_telepon = ?, alamat = ?, catatan = ?, aktif = ? WHERE id = ?",
                ps -> {
                    ps.setString(1, s.getNama());
                    ps.setString(2, s.getKontakTelepon());
                    ps.setString(3, s.getAlamat());
                    ps.setString(4, s.getCatatan());
                    ps.setInt(5, s.isAktif() ? 1 : 0);
                    ps.setLong(6, s.getId());
                },
                "mengubah supplier");
    }

    public void setAktif(long id, boolean aktif) {
        Sqls.update(koneksi, "UPDATE supplier SET aktif = ? WHERE id = ?",
                ps -> { ps.setInt(1, aktif ? 1 : 0); ps.setLong(2, id); },
                "mengubah status aktif supplier");
    }

    private static Supplier dariResultSet(ResultSet rs) throws SQLException {
        Supplier s = new Supplier();
        s.setId(rs.getLong("id"));
        s.setNama(rs.getString("nama"));
        s.setKontakTelepon(rs.getString("kontak_telepon"));
        s.setAlamat(rs.getString("alamat"));
        s.setCatatan(rs.getString("catatan"));
        s.setAktif(rs.getInt("aktif") == 1);
        return s;
    }
}
