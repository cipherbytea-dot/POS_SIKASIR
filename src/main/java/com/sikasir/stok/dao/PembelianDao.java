package com.sikasir.stok.dao;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.List;
import java.util.Optional;

import com.sikasir.stok.model.Pembelian;
import com.sikasir.stok.model.PembelianDetail;

/** DAO tabel pembelian + pembelian_detail. Transaksi lintas tabel diatur di service (Tx). */
public class PembelianDao {

    private final Connection koneksi;

    public PembelianDao(Connection koneksi) {
        this.koneksi = koneksi;
    }

    public long insert(Pembelian p) {
        return Sqls.insertReturningId(koneksi,
                "INSERT INTO pembelian (supplier_id, user_id, tanggal, nomor_nota, metode_bayar, total_bayar, catatan) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?)",
                ps -> {
                    ps.setLong(1, p.getSupplierId());
                    ps.setLong(2, p.getUserId());
                    ps.setString(3, p.getTanggal());
                    ps.setString(4, p.getNomorNota());
                    ps.setString(5, p.getMetodeBayar());
                    ps.setLong(6, p.getTotalBayar());
                    ps.setString(7, p.getCatatan());
                },
                "insert pembelian");
    }

    public long insertDetail(PembelianDetail d) {
        return Sqls.insertReturningId(koneksi,
                "INSERT INTO pembelian_detail (pembelian_id, produk_id, satuan, qty_dus, rasio_terpakai, "
                        + "qty_pcs, harga_beli_per_dus, harga_beli_per_pcs, diskon, subtotal) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                ps -> {
                    ps.setLong(1, d.getPembelianId());
                    ps.setLong(2, d.getProdukId());
                    ps.setString(3, d.getSatuan());
                    if (d.getQtyDus() == null) {
                        ps.setNull(4, Types.INTEGER);
                    } else {
                        ps.setInt(4, d.getQtyDus());
                    }
                    if (d.getRasioTerpakai() == null) {
                        ps.setNull(5, Types.INTEGER);
                    } else {
                        ps.setInt(5, d.getRasioTerpakai());
                    }
                    ps.setInt(6, d.getQtyPcs());
                    if (d.getHargaBeliPerDus() == null) {
                        ps.setNull(7, Types.INTEGER);
                    } else {
                        ps.setLong(7, d.getHargaBeliPerDus());
                    }
                    ps.setLong(8, d.getHargaBeliPerPcs());
                    ps.setLong(9, d.getDiskon());
                    ps.setLong(10, d.getSubtotal());
                },
                "insert pembelian_detail");
    }

    public void perbaruiTotal(long pembelianId, long totalBayar) {
        Sqls.update(koneksi, "UPDATE pembelian SET total_bayar = ? WHERE id = ?",
                ps -> { ps.setLong(1, totalBayar); ps.setLong(2, pembelianId); },
                "memperbarui total pembelian");
    }

    public Optional<Pembelian> cariId(long id) {
        return Sqls.queryOne(koneksi, "SELECT * FROM pembelian WHERE id = ?",
                ps -> ps.setLong(1, id), PembelianDao::dariResultSet, "mencari pembelian by id");
    }

    public List<PembelianDetail> detailUntuk(long pembelianId) {
        return Sqls.query(koneksi,
                "SELECT * FROM pembelian_detail WHERE pembelian_id = ? ORDER BY id",
                ps -> ps.setLong(1, pembelianId),
                PembelianDao::detailDariResultSet, "membaca detail pembelian");
    }

    public List<Pembelian> terbaru(int batas) {
        return Sqls.query(koneksi, "SELECT * FROM pembelian ORDER BY tanggal DESC, id DESC LIMIT ?",
                ps -> ps.setInt(1, batas),
                PembelianDao::dariResultSet, "membaca daftar pembelian terbaru");
    }

    private static Pembelian dariResultSet(ResultSet rs) throws SQLException {
        Pembelian p = new Pembelian();
        p.setId(rs.getLong("id"));
        p.setSupplierId(rs.getLong("supplier_id"));
        p.setUserId(rs.getLong("user_id"));
        p.setTanggal(rs.getString("tanggal"));
        p.setNomorNota(rs.getString("nomor_nota"));
        p.setMetodeBayar(rs.getString("metode_bayar"));
        p.setTotalBayar(rs.getLong("total_bayar"));
        p.setCatatan(rs.getString("catatan"));
        return p;
    }

    private static PembelianDetail detailDariResultSet(ResultSet rs) throws SQLException {
        PembelianDetail d = new PembelianDetail();
        d.setId(rs.getLong("id"));
        d.setPembelianId(rs.getLong("pembelian_id"));
        d.setProdukId(rs.getLong("produk_id"));
        d.setSatuan(rs.getString("satuan"));
        d.setQtyDus(Sqls.intOrNull(rs, "qty_dus"));
        d.setRasioTerpakai(Sqls.intOrNull(rs, "rasio_terpakai"));
        d.setQtyPcs(rs.getInt("qty_pcs"));
        d.setHargaBeliPerDus(Sqls.longOrNull(rs, "harga_beli_per_dus"));
        d.setHargaBeliPerPcs(rs.getLong("harga_beli_per_pcs"));
        d.setDiskon(rs.getLong("diskon"));
        d.setSubtotal(rs.getLong("subtotal"));
        return d;
    }
}
