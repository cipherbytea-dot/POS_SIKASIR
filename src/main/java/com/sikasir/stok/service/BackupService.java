package com.sikasir.stok.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.function.Supplier;

import com.sikasir.stok.dao.AuditLogDao;
import com.sikasir.stok.dao.BackupDao;
import com.sikasir.stok.db.Koneksi;
import com.sikasir.stok.model.AuditLog;
import com.sikasir.stok.util.TanggalWaktu;

/**
 * Backup konsisten satu berkas SQLite ke {@code backup/sikasir-YYYYMMDD.db} (PLAN §3.4 #9).
 *
 * <p>Menyalin lewat {@code VACUUM INTO} (bukan salin-byte polos) agar backup selalu konsisten
 * meskipun database sedang dipakai: SQLite sendiri yang menyalin halaman database dalam satu
 * transaksi baca — tidak mungkin menyalin file setengah-tulis.
 * Aksi dicatat ke audit_log (aksi {@code BACKUP}). Restore = salin kembali berkasnya (lihat README).
 */
public class BackupService {

    private final Path sumberDb;
    private final Path direktoriBackup;
    private final Supplier<Connection> bukaKoneksi;

    public BackupService() {
        this(Path.of("data", "sikasir.db"), Path.of("backup"), Koneksi::buka);
    }

    /** Konstruktor paket-privat untuk pengujian. */
    BackupService(Path sumberDb, Path direktoriBackup, Supplier<Connection> bukaKoneksi) {
        this.sumberDb = sumberDb;
        this.direktoriBackup = direktoriBackup;
        this.bukaKoneksi = bukaKoneksi;
    }

    /** Menjalankan backup; mengembalikan path berkas hasil. Gagal = ServiceException. */
    public Path backupSekarang() {
        if (!Files.isRegularFile(sumberDb)) {
            throw new ServiceException("Basis data belum ada — belum ada yang bisa dibackup.");
        }
        try (Connection koneksi = bukaKoneksi.get()) {
            Files.createDirectories(direktoriBackup);
            String nama = "sikasir-" + TanggalWaktu.tanggalSekarang().format(DateTimeFormatter.BASIC_ISO_DATE) + ".db";
            Path tujuan = direktoriBackup.resolve(nama);
            Files.deleteIfExists(tujuan); // VACUUM INTO menolak menimpa berkas yang sudah ada
            new BackupDao(koneksi).vacuumInto(tujuan.toAbsolutePath().toString());
            catatAudit(koneksi, nama);
            return tujuan;
        } catch (SQLException e) {
            throw new ServiceException("Backup gagal: " + e.getMessage());
        } catch (IOException | RuntimeException e) {
            throw new ServiceException("Backup gagal: " + e.getMessage());
        }
    }

    private void catatAudit(Connection koneksi, String namaFile) {
        try {
            AuditLog log = new AuditLog();
            log.setWaktu(TanggalWaktu.sekarang());
            log.setUserId(null);
            log.setAksi("BACKUP");
            log.setEntitas("database");
            log.setDetail("{\"file\":\"backup/" + namaFile + "\"}");
            new AuditLogDao(koneksi).insert(log);
        } catch (RuntimeException e) {
            // audit gagal tidak membatalkan backup yang sudah tersalin; cukup dicatat di log aplikasi
            java.util.logging.Logger.getLogger(BackupService.class.getName())
                    .warning("Gagal menulis audit BACKUP: " + e.getMessage());
        }
    }
}
