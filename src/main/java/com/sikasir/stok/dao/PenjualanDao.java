package com.sikasir.stok.dao;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import com.sikasir.stok.model.Penjualan;
import com.sikasir.stok.model.PenjualanDetail;

/** DAO tabel penjualan + penjualan_detail. Void hanya lewat setVoid (bukan DELETE). */
public class PenjualanDao {

    private final Connection koneksi;

    public PenjualanDao(Connection koneksi) {
        this.koneksi = koneksi;
    }

    public long insert(Penjualan p) {
        return Sqls.insertReturningId(koneksi,
                "INSERT INTO penjualan (user_id, sesi_id, waktu, total, bayar_tunai, kembalian, "
                        + "metode_bayar, status) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                ps -> {
                    ps.setLong(1, p.getUserId());
                    ps.setLong(2, p.getSesiId());
                    ps.setString(3, p.getWaktu());
                    ps.setLong(4, p.getTotal());
                    ps.setLong(5, p.getBayarTunai());
                    ps.setLong(6, p.getKembalian());
                    ps.setString(7, p.getMetodeBayar());
                    ps.setString(8, p.getStatus());
                },
                "insert penjualan");
    }

    public long insertDetail(PenjualanDetail d) {
        return Sqls.insertReturningId(koneksi,
                "INSERT INTO penjualan_detail (penjualan_id, produk_id, nama_produk_snapshot, qty_pcs, "
                        + "harga_jual_satuan, subtotal, hpp_satuan_snapshot) VALUES (?, ?, ?, ?, ?, ?, ?)",
                ps -> {
                    ps.setLong(1, d.getPenjualanId());
                    ps.setLong(2, d.getProdukId());
                    ps.setString(3, d.getNamaProdukSnapshot());
                    ps.setInt(4, d.getQtyPcs());
                    ps.setLong(5, d.getHargaJualSatuan());
                    ps.setLong(6, d.getSubtotal());
                    ps.setLong(7, d.getHppSatuanSnapshot());
                },
                "insert penjualan_detail");
    }

    public Optional<Penjualan> cariId(long id) {
        return Sqls.queryOne(koneksi, "SELECT * FROM penjualan WHERE id = ?",
                ps -> ps.setLong(1, id), PenjualanDao::dariResultSet, "mencari penjualan by id");
    }

    public List<PenjualanDetail> detailUntuk(long penjualanId) {
        return Sqls.query(koneksi,
                "SELECT * FROM penjualan_detail WHERE penjualan_id = ? ORDER BY id",
                ps -> ps.setLong(1, penjualanId),
                PenjualanDao::detailDariResultSet, "membaca detail penjualan");
    }

    /** Nama kasir pencatat transaksi — dipakai pratinjau struk (read-only). */
    public Optional<String> namaKasir(long penjualanId) {
        return Sqls.queryOne(koneksi,
                "SELECT u.nama_lengkap FROM penjualan p JOIN users u ON u.id = p.user_id "
                        + "WHERE p.id = ?",
                ps -> ps.setLong(1, penjualanId),
                rs -> rs.getString(1), "membaca nama kasir penjualan");
    }

    public List<Penjualan> terbaru(int batas) {
        return Sqls.query(koneksi, "SELECT * FROM penjualan ORDER BY waktu DESC, id DESC LIMIT ?",
                ps -> ps.setInt(1, batas),
                PenjualanDao::dariResultSet, "membaca penjualan terbaru");
    }

    public List<Penjualan> perSesi(long sesiId) {
        return Sqls.query(koneksi, "SELECT * FROM penjualan WHERE sesi_id = ? ORDER BY id",
                ps -> ps.setLong(1, sesiId),
                PenjualanDao::dariResultSet, "membaca penjualan per sesi");
    }

    /**
     * Tandai VOID — hanya dari status LUNAS; baris tidak pernah dihapus.
     * Mengembalikan true bila berhasil (satu baris berubah), false bila sudah VOID.
     */
    public boolean setVoid(long id, long voidOlehUserId, String alasan, String voidPada) {
        int baris = Sqls.update(koneksi,
                "UPDATE penjualan SET status = 'VOID', void_oleh_user_id = ?, void_alasan = ?, void_pada = ? "
                        + "WHERE id = ? AND status = 'LUNAS'",
                ps -> {
                    ps.setLong(1, voidOlehUserId);
                    ps.setString(2, alasan);
                    ps.setString(3, voidPada);
                    ps.setLong(4, id);
                },
                "mem-void penjualan");
        return baris == 1;
    }

    private static Penjualan dariResultSet(ResultSet rs) throws SQLException {
        Penjualan p = new Penjualan();
        p.setId(rs.getLong("id"));
        p.setUserId(rs.getLong("user_id"));
        p.setSesiId(rs.getLong("sesi_id"));
        p.setWaktu(rs.getString("waktu"));
        p.setTotal(rs.getLong("total"));
        p.setBayarTunai(rs.getLong("bayar_tunai"));
        p.setKembalian(rs.getLong("kembalian"));
        p.setMetodeBayar(rs.getString("metode_bayar"));
        p.setStatus(rs.getString("status"));
        p.setVoidOlehUserId(Sqls.longOrNull(rs, "void_oleh_user_id"));
        p.setVoidAlasan(rs.getString("void_alasan"));
        p.setVoidPada(rs.getString("void_pada"));
        return p;
    }

    private static PenjualanDetail detailDariResultSet(ResultSet rs) throws SQLException {
        PenjualanDetail d = new PenjualanDetail();
        d.setId(rs.getLong("id"));
        d.setPenjualanId(rs.getLong("penjualan_id"));
        d.setProdukId(rs.getLong("produk_id"));
        d.setNamaProdukSnapshot(rs.getString("nama_produk_snapshot"));
        d.setQtyPcs(rs.getInt("qty_pcs"));
        d.setHargaJualSatuan(rs.getLong("harga_jual_satuan"));
        d.setSubtotal(rs.getLong("subtotal"));
        d.setHppSatuanSnapshot(rs.getLong("hpp_satuan_snapshot"));
        return d;
    }
}
