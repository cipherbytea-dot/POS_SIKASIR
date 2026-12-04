package com.sikasir.stok.db;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.logging.Logger;

/**
 * Template transaksi JDBC eksplisit: {@code autoCommit = false} → kerja → commit,
 * atau rollback total bila gagal. Dipakai untuk SEMUA operasi multi-tabel
 * (pembelian, penjualan, void, tutup sesi, opname) agar tidak pernah ada baris yatim.
 *
 * <p>Kebijakan rollback: {@link RuntimeException} dari lambda (mis. {@code ServiceException})
 * dilempar APA ADANYA setelah rollback agar pesan validasi sampai ke pengguna;
 * {@code SQLException} dibungkus {@link DbException}.
 */
public final class Tx {

    private static final Logger LOG = Logger.getLogger(Tx.class.getName());

    private Tx() {
        // kelas utilitas — tidak diinstansiasi
    }

    @FunctionalInterface
    public interface PekerjaanTx<T> {
        T jalankan(Connection koneksi) throws SQLException;
    }

    /** Membuka koneksi baru, menjalankan pekerjaan dalam transaksi, lalu menutup koneksi. */
    public static <T> T jalan(PekerjaanTx<T> pekerjaan) {
        try (Connection koneksi = Koneksi.buka()) {
            return jalan(koneksi, pekerjaan);
        } catch (SQLException e) {
            throw new DbException("Gagal menutup koneksi setelah transaksi", e);
        }
    }

    /**
     * Menjalankan pekerjaan dalam transaksi pada koneksi yang DIBERIKAN (tidak ditutup di sini).
     * Rollback otomatis bila pekerjaan melempar; exception dibungkus {@link DbException}.
     */
    public static <T> T jalan(Connection koneksi, PekerjaanTx<T> pekerjaan) {
        boolean sebelumnya;
        try {
            sebelumnya = koneksi.getAutoCommit();
            koneksi.setAutoCommit(false);
        } catch (SQLException e) {
            throw new DbException("Gagal memulai transaksi", e);
        }
        try {
            T hasil = pekerjaan.jalankan(koneksi);
            koneksi.commit();
            kembalikanAutoCommit(koneksi, sebelumnya);
            return hasil;
        } catch (SQLException | RuntimeException e) {
            rollback(koneksi);
            kembalikanAutoCommit(koneksi, sebelumnya);
            if (e instanceof RuntimeException re) {
                LOG.warning("Transaksi di-rollback: " + re);
                throw re;
            }
            throw new DbException("Transaksi dibatalkan, seluruh perubahan di-rollback", e);
        }
    }

    private static void rollback(Connection koneksi) {
        try {
            koneksi.rollback();
        } catch (SQLException e) {
            // rollback gagal: log lewat exception asli yang akan dilempar pemanggil
            throw new DbException("Rollback gagal — database mungkin tidak konsisten", e);
        }
    }

    private static void kembalikanAutoCommit(Connection koneksi, boolean nilai) {
        try {
            koneksi.setAutoCommit(nilai);
        } catch (SQLException e) {
            throw new DbException("Gagal mengembalikan mode auto-commit", e);
        }
    }
}
