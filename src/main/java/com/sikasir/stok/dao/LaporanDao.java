package com.sikasir.stok.dao;

import java.sql.Connection;
import java.util.List;

/**
 * DAO khusus laporan: agregasi lintas tabel (read-only).
 * Bukan bagian dari inventaris F1.2 — ditambahkan khusus F2.7.
 */
public class LaporanDao {

    private final Connection koneksi;

    public LaporanDao(Connection koneksi) {
        this.koneksi = koneksi;
    }

    /** Ringkasan laba kotor pada rentang tanggal (basis LUNAS). */
    public record LabaRugiRow(long omzet, long hpp, long jumlahTransaksi) {
    }

    public LabaRugiRow labaRugi(String dari, String sampai) {
        String sql = "SELECT COALESCE(SUM(pd.subtotal), 0) AS omzet, "
                + "COALESCE(SUM(pd.qty_pcs * pd.hpp_satuan_snapshot), 0) AS hpp, "
                + "COUNT(DISTINCT p.id) AS jumlah_transaksi "
                + "FROM penjualan p JOIN penjualan_detail pd ON pd.penjualan_id = p.id "
                + "WHERE p.status = 'LUNAS' AND date(p.waktu) BETWEEN ? AND ?";
        return Sqls.queryOne(koneksi, sql,
                ps -> { ps.setString(1, dari); ps.setString(2, sampai); },
                rs -> new LabaRugiRow(rs.getLong("omzet"), rs.getLong("hpp"),
                        rs.getLong("jumlah_transaksi")),
                "menghitung laba rugi").orElseThrow();
    }

    /** Total nilai kerugian opname (sen) pada rentang tanggal, dari detail JSON audit. */
    public List<String> detailOpname(String dari, String sampai) {
        return Sqls.query(koneksi,
                "SELECT detail FROM audit_log WHERE aksi = 'STOCK_OPNAME' AND date(waktu) BETWEEN ? AND ?",
                ps -> { ps.setString(1, dari); ps.setString(2, sampai); },
                rs -> rs.getString(1), "membaca audit opname");
    }

    public record OmzetHarian(String tanggal, long omzet) {
    }

    public List<OmzetHarian> omzetHarian(String dari, String sampai) {
        return Sqls.query(koneksi,
                "SELECT date(waktu) AS tanggal, COALESCE(SUM(total), 0) AS omzet "
                        + "FROM penjualan WHERE status = 'LUNAS' AND date(waktu) BETWEEN ? AND ? "
                        + "GROUP BY date(waktu) ORDER BY tanggal",
                ps -> { ps.setString(1, dari); ps.setString(2, sampai); },
                rs -> new OmzetHarian(rs.getString("tanggal"), rs.getLong("omzet")),
                "menghitung omzet harian");
    }

    public record LabaKategori(String kategori, long omzet, long laba) {
    }

    public List<LabaKategori> labaPerKategori(String dari, String sampai) {
        return Sqls.query(koneksi,
                "SELECT k.nama AS kategori, COALESCE(SUM(pd.subtotal), 0) AS omzet, "
                        + "COALESCE(SUM(pd.qty_pcs * (pd.harga_jual_satuan - pd.hpp_satuan_snapshot)), 0) AS laba "
                        + "FROM penjualan p "
                        + "JOIN penjualan_detail pd ON pd.penjualan_id = p.id "
                        + "JOIN produk pr ON pr.id = pd.produk_id "
                        + "JOIN kategori_produk k ON k.id = pr.kategori_id "
                        + "WHERE p.status = 'LUNAS' AND date(p.waktu) BETWEEN ? AND ? "
                        + "GROUP BY k.nama ORDER BY laba DESC",
                ps -> { ps.setString(1, dari); ps.setString(2, sampai); },
                rs -> new LabaKategori(rs.getString("kategori"), rs.getLong("omzet"), rs.getLong("laba")),
                "menghitung laba per kategori");
    }

    public record RekapNota(long id, String tanggal, String nomorNota, String supplier,
                            int jumlahItem, int totalPcs, long totalBayar, String petugas) {
    }

    public List<RekapNota> rekapPembelian(String dari, String sampai) {
        return Sqls.query(koneksi,
                "SELECT p.id, p.tanggal, p.nomor_nota, s.nama AS supplier, p.total_bayar, "
                        + "(SELECT COUNT(*) FROM pembelian_detail pd WHERE pd.pembelian_id = p.id) AS jumlah_item, "
                        + "(SELECT COALESCE(SUM(pd.qty_pcs), 0) FROM pembelian_detail pd WHERE pd.pembelian_id = p.id) AS total_pcs, "
                        + "u.nama_lengkap AS petugas "
                        + "FROM pembelian p JOIN supplier s ON s.id = p.supplier_id "
                        + "JOIN users u ON u.id = p.user_id "
                        + "WHERE p.tanggal BETWEEN ? AND ? ORDER BY p.tanggal DESC, p.id DESC",
                ps -> { ps.setString(1, dari); ps.setString(2, sampai); },
                rs -> new RekapNota(rs.getLong("id"), rs.getString("tanggal"), rs.getString("nomor_nota"),
                        rs.getString("supplier"), rs.getInt("jumlah_item"), rs.getInt("total_pcs"),
                        rs.getLong("total_bayar"), rs.getString("petugas")),
                "membaca rekap pembelian");
    }

    public record StokKedaluwarsa(long produkId, String nama, String tanggalExpired,
                                  int stok, long hppSen) {
    }

    public List<StokKedaluwarsa> stokKedaluwarsa(String batasTanggal) {
        return Sqls.query(koneksi,
                "SELECT id, nama, tanggal_expired, stok_pcs, hpp_terkini FROM produk "
                        + "WHERE aktif = 1 AND tanggal_expired IS NOT NULL AND tanggal_expired <= ? "
                        + "ORDER BY tanggal_expired",
                ps -> ps.setString(1, batasTanggal),
                rs -> new StokKedaluwarsa(rs.getLong("id"), rs.getString("nama"),
                        rs.getString("tanggal_expired"), rs.getInt("stok_pcs"), rs.getLong("hpp_terkini")),
                "membaca stok kedaluwarsa");
    }

    public long valuasiPersediaan() {
        return Sqls.queryOne(koneksi,
                "SELECT COALESCE(SUM(CAST(stok_pcs AS INTEGER) * hpp_terkini), 0) FROM produk WHERE aktif = 1",
                ps -> { }, rs -> rs.getLong(1), "menghitung valuasi persediaan").orElse(0L);
    }
}
