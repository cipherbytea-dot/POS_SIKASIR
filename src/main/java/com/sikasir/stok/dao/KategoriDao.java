package com.sikasir.stok.dao;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import com.sikasir.stok.model.Kategori;

/** DAO tabel kategori_produk. Hanya PreparedStatement; tanpa aturan bisnis. */
public class KategoriDao {

    private final Connection koneksi;

    public KategoriDao(Connection koneksi) {
        this.koneksi = koneksi;
    }

    public long insert(Kategori k) {
        return Sqls.insertReturningId(koneksi,
                "INSERT INTO kategori_produk (nama, warna_hex, urutan, aktif) VALUES (?, ?, ?, ?)",
                ps -> {
                    ps.setString(1, k.getNama());
                    ps.setString(2, k.getWarnaHex());
                    ps.setInt(3, k.getUrutan());
                    ps.setInt(4, k.isAktif() ? 1 : 0);
                },
                "insert kategori_produk");
    }

    public Optional<Kategori> cariId(long id) {
        return Sqls.queryOne(koneksi, "SELECT * FROM kategori_produk WHERE id = ?",
                ps -> ps.setLong(1, id), KategoriDao::dariResultSet, "mencari kategori by id");
    }

    /** Cari persis berdasarkan nama (case-insensitive) — untuk validasi duplikat nama. */
    public Optional<Kategori> cariNama(String nama) {
        return Sqls.queryOne(koneksi, "SELECT * FROM kategori_produk WHERE LOWER(nama) = LOWER(?)",
                ps -> ps.setString(1, nama), KategoriDao::dariResultSet, "mencari kategori by nama");
    }

    /** Pencarian untuk halaman Kelola Kategori; kata kosong/blank mengembalikan semua (urut tampilan). */
    public List<Kategori> cari(String kata) {
        String bersih = kata == null ? "" : kata.trim();
        if (bersih.isEmpty()) {
            return semua();
        }
        return Sqls.query(koneksi,
                "SELECT * FROM kategori_produk WHERE nama LIKE ? ESCAPE '\\' ORDER BY urutan, nama",
                ps -> ps.setString(1, Sqls.polaCari(bersih)), KategoriDao::dariResultSet, "mencari kategori");
    }

    public List<Kategori> semua() {
        return Sqls.query(koneksi, "SELECT * FROM kategori_produk ORDER BY urutan, nama",
                ps -> { }, KategoriDao::dariResultSet, "membaca semua kategori");
    }

    public List<Kategori> aktif() {
        return Sqls.query(koneksi, "SELECT * FROM kategori_produk WHERE aktif = 1 ORDER BY urutan, nama",
                ps -> { }, KategoriDao::dariResultSet, "membaca kategori aktif");
    }

    public void ubah(Kategori k) {
        Sqls.update(koneksi,
                "UPDATE kategori_produk SET nama = ?, warna_hex = ?, urutan = ?, aktif = ? WHERE id = ?",
                ps -> {
                    ps.setString(1, k.getNama());
                    ps.setString(2, k.getWarnaHex());
                    ps.setInt(3, k.getUrutan());
                    ps.setInt(4, k.isAktif() ? 1 : 0);
                    ps.setLong(5, k.getId());
                },
                "mengubah kategori_produk");
    }

    public void setAktif(long id, boolean aktif) {
        Sqls.update(koneksi, "UPDATE kategori_produk SET aktif = ? WHERE id = ?",
                ps -> { ps.setInt(1, aktif ? 1 : 0); ps.setLong(2, id); },
                "mengubah status aktif kategori_produk");
    }

    private static Kategori dariResultSet(ResultSet rs) throws SQLException {
        Kategori k = new Kategori();
        k.setId(rs.getLong("id"));
        k.setNama(rs.getString("nama"));
        k.setWarnaHex(rs.getString("warna_hex"));
        k.setUrutan(rs.getInt("urutan"));
        k.setAktif(rs.getInt("aktif") == 1);
        return k;
    }
}
