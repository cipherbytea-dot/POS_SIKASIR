package com.sikasir.stok.dao;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.sikasir.stok.db.DbException;
import com.sikasir.stok.model.Produk;

/** DAO tabel produk. Hanya PreparedStatement; tanpa aturan bisnis. */
public class ProdukDao {

    private final Connection koneksi;

    public ProdukDao(Connection koneksi) {
        this.koneksi = koneksi;
    }

    public long insert(Produk p) {
        return Sqls.insertReturningId(koneksi,
                "INSERT INTO produk (nama, kategori_id, harga_jual, stok_pcs, rasio_konversi, hpp_terkini, "
                        + "stok_minimum, tanggal_expired, barcode, aktif) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                ps -> {
                    ps.setString(1, p.getNama());
                    ps.setLong(2, p.getKategoriId());
                    ps.setLong(3, p.getHargaJual());
                    ps.setInt(4, p.getStokPcs());
                    if (p.getRasioKonversi() == null) {
                        ps.setNull(5, Types.INTEGER);
                    } else {
                        ps.setInt(5, p.getRasioKonversi());
                    }
                    ps.setLong(6, p.getHppTerkini());
                    ps.setInt(7, p.getStokMinimum());
                    ps.setString(8, p.getTanggalExpired());
                    ps.setString(9, p.getBarcode());
                    ps.setInt(10, p.isAktif() ? 1 : 0);
                },
                "insert produk");
    }

    public Optional<Produk> cariId(long id) {
        return Sqls.queryOne(koneksi, "SELECT * FROM produk WHERE id = ?",
                ps -> ps.setLong(1, id), ProdukDao::dariResultSet, "mencari produk by id");
    }

    /** Cari persis berdasarkan nama (case-insensitive) — untuk validasi duplikat nama. */
    public Optional<Produk> cariNama(String nama) {
        return Sqls.queryOne(koneksi, "SELECT * FROM produk WHERE LOWER(nama) = LOWER(?)",
                ps -> ps.setString(1, nama), ProdukDao::dariResultSet, "mencari produk by nama");
    }

    /**
     * Pencarian + filter kategori + paging (layar Inventaris).
     * kata kosong = semua produk; kategoriId null = semua kategori.
     */
    public List<Produk> cari(String kata, Long kategoriId, int batas, int offset) {
        return cari(kata, kategoriId, batas, offset, false);
    }

    /** Seperti {@link #cari}, tetapi hanya produk aktif — POS & Inventaris tidak boleh menampilkan arsip. */
    public List<Produk> cariAktif(String kata, Long kategoriId, int batas, int offset) {
        return cari(kata, kategoriId, batas, offset, true);
    }

    /** Jumlah baris untuk kata kunci + filter yang sama (untuk paging). */
    public long hitung(String kata, Long kategoriId) {
        return hitung(kata, kategoriId, false);
    }

    /** Seperti {@link #hitung}, tetapi hanya produk aktif. */
    public long hitungAktif(String kata, Long kategoriId) {
        return hitung(kata, kategoriId, true);
    }

    private List<Produk> cari(String kata, Long kategoriId, int batas, int offset, boolean hanyaAktif) {
        StringBuilder sql = new StringBuilder("SELECT * FROM produk WHERE 1 = 1");
        List<Object> parameter = new ArrayList<>();
        tambahFilter(sql, parameter, kata, kategoriId, hanyaAktif);
        // Urutan id = urutan input produk (foto acuan POS & Inventaris menampilkan urutan input,
        // bukan alfabetis); stok opname juga menelusuri produk sesuai urutan ini.
        sql.append(" ORDER BY id LIMIT ? OFFSET ?");
        parameter.add(batas);
        parameter.add(offset);
        return Sqls.query(koneksi, sql.toString(), ps -> {
            isiParameter(ps, parameter);
        }, ProdukDao::dariResultSet, "mencari produk");
    }

    private long hitung(String kata, Long kategoriId, boolean hanyaAktif) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM produk WHERE 1 = 1");
        List<Object> parameter = new ArrayList<>();
        tambahFilter(sql, parameter, kata, kategoriId, hanyaAktif);
        return Sqls.queryOne(koneksi, sql.toString(), ps -> isiParameter(ps, parameter),
                rs -> rs.getLong(1), "menghitung produk").orElse(0L);
    }

    private static void tambahFilter(StringBuilder sql, List<Object> parameter, String kata,
                                     Long kategoriId, boolean hanyaAktif) {
        if (hanyaAktif) {
            sql.append(" AND aktif = 1");
        }
        if (kata != null && !kata.trim().isEmpty()) {
            sql.append(" AND (nama LIKE ? ESCAPE '\\' OR barcode = ?)");
            parameter.add(Sqls.polaCari(kata));
            parameter.add(kata.trim());
        }
        if (kategoriId != null) {
            sql.append(" AND kategori_id = ?");
            parameter.add(kategoriId.longValue());
        }
    }

    private static void isiParameter(java.sql.PreparedStatement ps, List<Object> parameter) throws SQLException {
        for (int i = 0; i < parameter.size(); i++) {
            Object nilai = parameter.get(i);
            if (nilai instanceof Long l) {
                ps.setLong(i + 1, l);
            } else if (nilai instanceof Integer n) {
                ps.setInt(i + 1, n);
            } else {
                ps.setString(i + 1, String.valueOf(nilai));
            }
        }
    }

    /** Update data master; stok dan HPP sengaja TIDAK diubah di sini (lewat metode khusus). */
    public void ubah(Produk p) {
        Sqls.update(koneksi,
                "UPDATE produk SET nama = ?, kategori_id = ?, harga_jual = ?, rasio_konversi = ?, "
                        + "stok_minimum = ?, tanggal_expired = ?, barcode = ?, aktif = ? WHERE id = ?",
                ps -> {
                    ps.setString(1, p.getNama());
                    ps.setLong(2, p.getKategoriId());
                    ps.setLong(3, p.getHargaJual());
                    if (p.getRasioKonversi() == null) {
                        ps.setNull(4, Types.INTEGER);
                    } else {
                        ps.setInt(4, p.getRasioKonversi());
                    }
                    ps.setInt(5, p.getStokMinimum());
                    ps.setString(6, p.getTanggalExpired());
                    ps.setString(7, p.getBarcode());
                    ps.setInt(8, p.isAktif() ? 1 : 0);
                    ps.setLong(9, p.getId());
                },
                "mengubah produk");
    }

    /**
     * Kurangi stok secara atomik dengan guard stok cukup.
     * Mengembalikan true bila berhasil; false bila stok kurang (stok tidak berubah).
     */
    public boolean kurangiStok(long id, int qty) {
        String sql = "UPDATE produk SET stok_pcs = stok_pcs - ? WHERE id = ? AND stok_pcs >= ?";
        return Sqls.update(koneksi, sql,
                ps -> { ps.setInt(1, qty); ps.setLong(2, id); ps.setInt(3, qty); },
                "mengurangi stok produk") == 1;
    }

    /**
     * Set stok ke nilai absolut — khusus stock opname (penyesuaian hasil hitung fisik).
     * Penjualan/pembelian TIDAK boleh memakai ini (harus lewat tambah/kurangi).
     */
    public void setStok(long id, int stok) {
        if (stok < 0) {
            throw new IllegalArgumentException("Stok tidak boleh negatif");
        }
        Sqls.update(koneksi, "UPDATE produk SET stok_pcs = ? WHERE id = ?",
                ps -> { ps.setInt(1, stok); ps.setLong(2, id); },
                "menyetel stok produk (opname)");
    }

    /** Tambah stok (pembelian/penerimaan). qty harus positif. */
    public void tambahStok(long id, int qty) {
        if (qty <= 0) {
            throw new IllegalArgumentException("qty tambah stok harus > 0");
        }
        Sqls.update(koneksi, "UPDATE produk SET stok_pcs = stok_pcs + ? WHERE id = ?",
                ps -> { ps.setInt(1, qty); ps.setLong(2, id); },
                "menambah stok produk");
    }

    public void updateHpp(long id, long hppSen) {
        Sqls.update(koneksi, "UPDATE produk SET hpp_terkini = ? WHERE id = ?",
                ps -> { ps.setLong(1, hppSen); ps.setLong(2, id); },
                "memperbarui HPP produk");
    }

    public void setAktif(long id, boolean aktif) {
        Sqls.update(koneksi, "UPDATE produk SET aktif = ? WHERE id = ?",
                ps -> { ps.setInt(1, aktif ? 1 : 0); ps.setLong(2, id); },
                "mengubah status aktif produk");
    }

    private static Produk dariResultSet(ResultSet rs) throws SQLException {
        Produk p = new Produk();
        p.setId(rs.getLong("id"));
        p.setNama(rs.getString("nama"));
        p.setKategoriId(rs.getLong("kategori_id"));
        p.setHargaJual(rs.getLong("harga_jual"));
        p.setStokPcs(rs.getInt("stok_pcs"));
        p.setRasioKonversi(Sqls.intOrNull(rs, "rasio_konversi"));
        p.setHppTerkini(rs.getLong("hpp_terkini"));
        p.setStokMinimum(rs.getInt("stok_minimum"));
        p.setTanggalExpired(rs.getString("tanggal_expired"));
        p.setBarcode(rs.getString("barcode"));
        p.setAktif(rs.getInt("aktif") == 1);
        return p;
    }
}
