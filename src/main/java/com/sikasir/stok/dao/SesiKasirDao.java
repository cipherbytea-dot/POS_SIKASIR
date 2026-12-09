package com.sikasir.stok.dao;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import com.sikasir.stok.model.SesiKasir;

/** DAO tabel sesi_kasir. Satu terminal = satu sesi AKTIF; sesi TUTUP beku. */
public class SesiKasirDao {

    private final Connection koneksi;

    public SesiKasirDao(Connection koneksi) {
        this.koneksi = koneksi;
    }

    public long buka(SesiKasir sesi) {
        return Sqls.insertReturningId(koneksi,
                "INSERT INTO sesi_kasir (dibuka_oleh_user_id, mulai, modal_awal, status) VALUES (?, ?, ?, 'AKTIF')",
                ps -> {
                    ps.setLong(1, sesi.getDibukaOlehUserId());
                    ps.setString(2, sesi.getMulai());
                    ps.setLong(3, sesi.getModalAwal());
                },
                "membuka sesi kasir");
    }

    /**
     * Membuka sesi dengan nomor eksplisit — hanya untuk seeder data demo agar penomoran
     * sesi sesuai PLAN §3.6 (#08-#12). Alur aplikasi biasa selalu memakai {@link #buka(SesiKasir)}.
     */
    public long bukaDenganId(long id, SesiKasir sesi) {
        Sqls.update(koneksi,
                "INSERT INTO sesi_kasir (id, dibuka_oleh_user_id, mulai, modal_awal, status) "
                        + "VALUES (?, ?, ?, ?, 'AKTIF')",
                ps -> {
                    ps.setLong(1, id);
                    ps.setLong(2, sesi.getDibukaOlehUserId());
                    ps.setString(3, sesi.getMulai());
                    ps.setLong(4, sesi.getModalAwal());
                },
                "membuka sesi kasir demo");
        return id;
    }

    public Optional<SesiKasir> sesiAktif() {
        return Sqls.queryOne(koneksi,
                "SELECT * FROM sesi_kasir WHERE status = 'AKTIF' ORDER BY id DESC LIMIT 1",
                ps -> { }, SesiKasirDao::dariResultSet, "mencari sesi kasir AKTIF");
    }

    public Optional<SesiKasir> cariId(long id) {
        return Sqls.queryOne(koneksi, "SELECT * FROM sesi_kasir WHERE id = ?",
                ps -> ps.setLong(1, id), SesiKasirDao::dariResultSet, "mencari sesi kasir by id");
    }

    /** Menutup sesi; hanya berlaku bila masih AKTIF. Mengembalikan true bila berhasil. */
    public boolean tutup(long id, long uangFisik, long selisih, String catatanSelisih,
                         long ditutupOlehUserId, String selesai) {
        int baris = Sqls.update(koneksi,
                "UPDATE sesi_kasir SET status = 'TUTUP', uang_fisik = ?, selisih = ?, catatan_selisih = ?, "
                        + "ditutup_oleh_user_id = ?, selesai = ? WHERE id = ? AND status = 'AKTIF'",
                ps -> {
                    ps.setLong(1, uangFisik);
                    ps.setLong(2, selisih);
                    ps.setString(3, catatanSelisih);
                    ps.setLong(4, ditutupOlehUserId);
                    ps.setString(5, selesai);
                    ps.setLong(6, id);
                },
                "menutup sesi kasir");
        return baris == 1;
    }

    /** Sesi TUTUP terakhir — sumber default modal awal sesi berikutnya. */
    /** Nomor sesi berikutnya (id terakhir + 1) untuk judul dialog Buka Sesi. */
    public long nomorBerikutnya() {
        return Sqls.queryOne(koneksi,
                "SELECT COALESCE(MAX(id), 0) + 1 FROM sesi_kasir",
                ps -> { }, rs -> rs.getLong(1), "menghitung nomor sesi berikutnya").orElse(1L);
    }

    public Optional<SesiKasir> sesiTutupTerakhir() {
        return Sqls.queryOne(koneksi,
                "SELECT * FROM sesi_kasir WHERE status = 'TUTUP' ORDER BY id DESC LIMIT 1",
                ps -> { }, SesiKasirDao::dariResultSet, "mencari sesi tutup terakhir");
    }

    /** Tambah penyesuaian void (lintas sesi) pada sesi AKTIF yang berjalan. */
    public boolean tambahPenyesuaianVoid(long id, long sen) {
        int baris = Sqls.update(koneksi,
                "UPDATE sesi_kasir SET penyesuaian_void = penyesuaian_void + ? WHERE id = ? AND status = 'AKTIF'",
                ps -> { ps.setLong(1, sen); ps.setLong(2, id); },
                "menambah penyesuaian void sesi");
        return baris == 1;
    }

    /** Tambah pengeluaran (petty cash) pada sesi AKTIF berikut catatannya. */
    public boolean tambahPengeluaran(long id, long sen, String catatan) {
        int baris = Sqls.update(koneksi,
                "UPDATE sesi_kasir SET pengeluaran = pengeluaran + ?, pengeluaran_catatan = ? "
                        + "WHERE id = ? AND status = 'AKTIF'",
                ps -> { ps.setLong(1, sen); ps.setString(2, catatan); ps.setLong(3, id); },
                "menambah pengeluaran sesi");
        return baris == 1;
    }

    public List<SesiKasir> riwayat(int batas) {
        return Sqls.query(koneksi, "SELECT * FROM sesi_kasir ORDER BY id DESC LIMIT ?",
                ps -> ps.setInt(1, batas),
                SesiKasirDao::dariResultSet, "membaca riwayat sesi kasir");
    }

    private static SesiKasir dariResultSet(ResultSet rs) throws SQLException {
        SesiKasir s = new SesiKasir();
        s.setId(rs.getLong("id"));
        s.setDibukaOlehUserId(rs.getLong("dibuka_oleh_user_id"));
        s.setMulai(rs.getString("mulai"));
        s.setSelesai(rs.getString("selesai"));
        s.setModalAwal(rs.getLong("modal_awal"));
        s.setPengeluaran(rs.getLong("pengeluaran"));
        s.setPengeluaranCatatan(rs.getString("pengeluaran_catatan"));
        s.setPenyesuaianVoid(rs.getLong("penyesuaian_void"));
        s.setUangFisik(Sqls.longOrNull(rs, "uang_fisik"));
        s.setSelisih(Sqls.longOrNull(rs, "selisih"));
        s.setCatatanSelisih(rs.getString("catatan_selisih"));
        s.setDitutupOlehUserId(Sqls.longOrNull(rs, "ditutup_oleh_user_id"));
        s.setStatus(rs.getString("status"));
        return s;
    }
}
