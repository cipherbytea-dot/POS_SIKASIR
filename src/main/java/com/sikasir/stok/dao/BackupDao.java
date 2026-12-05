package com.sikasir.stok.dao;

/** DAO khusus backup: salinan konsisten database via perintah SQLite VACUUM INTO. */
public class BackupDao {

    private final java.sql.Connection koneksi;

    public BackupDao(java.sql.Connection koneksi) {
        this.koneksi = koneksi;
    }

    /**
     * Menyalin database ke {@code tujuanAbsolut} secara konsisten.
     * Tujuan TIDAK boleh sudah ada (batasan VACUUM INTO) — hapus dulu bila perlu.
     */
    public void vacuumInto(String tujuanAbsolut) {
        // VACUUM INTO tidak menerima parameter terikat; path di-escape manual (hanya kutip tunggal yang di-double)
        String path = tujuanAbsolut.replace("'", "''");
        Sqls.exec(koneksi, "VACUUM INTO '" + path + "'", "backup VACUUM INTO");
    }
}
