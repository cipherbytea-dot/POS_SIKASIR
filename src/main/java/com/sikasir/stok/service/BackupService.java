package com.sikasir.stok.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.function.Supplier;

import com.sikasir.stok.dao.AuditLogDao;
import com.sikasir.stok.db.Koneksi;
import com.sikasir.stok.model.AuditLog;
import com.sikasir.stok.util.TanggalWaktu;

/**
 * Backup satu berkas SQLite ke {@code backup/sikasir-YYYYMMDD.db} (PLAN §3.4 #9).
 * Aksi dicatat ke audit_log (aksi {@code BACKUP}). Restore = salin kembali berkasnya (lihat README).
 */
public class BackupService {

    private final Path sumberDb;
    private final Path direktoriBackup;
    private final Supplier<Connection> bukaAudit;

    public BackupService() {
        this(Path.of("data", "sikasir.db"), Path.of("backup"), Koneksi::buka);
    }

    /** Konstruktor paket-privat untuk pengujian. */
    BackupService(Path sumberDb, Path direktoriBackup, Supplier<Connection> bukaAudit) {
        this.sumberDb = sumberDb;
        this.direktoriBackup = direktoriBackup;
        this.bukaAudit = bukaAudit;
    }

    /** Menjalankan backup; mengembalikan path berkas hasil. Gagal = ServiceException. */
    public Path backupSekarang() {
        if (!Files.isRegularFile(sumberDb)) {
            throw new ServiceException("Basis data belum ada — belum ada yang bisa dibackup.");
        }
        try {
            Files.createDirectories(direktoriBackup);
            String nama = "sikasir-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + ".db";
            Path tujuan = direktoriBackup.resolve(nama);
            Files.copy(sumberDb, tujuan, StandardCopyOption.REPLACE_EXISTING);
            catatAudit(nama);
            return tujuan;
        } catch (IOException | RuntimeException e) {
            throw new ServiceException("Backup gagal: " + e.getMessage());
        }
    }

    private void catatAudit(String namaFile) {
        try (Connection k = bukaAudit.get()) {
            AuditLog log = new AuditLog();
            log.setWaktu(TanggalWaktu.sekarang());
            log.setUserId(null);
            log.setAksi("BACKUP");
            log.setEntitas("database");
            log.setDetail("{\"file\":\"backup/" + namaFile + "\"}");
            new AuditLogDao(k).insert(log);
        } catch (SQLException | RuntimeException e) {
            // audit gagal tidak membatalkan backup yang sudah tersalin; cukup dicatat di log aplikasi
            java.util.logging.Logger.getLogger(BackupService.class.getName())
                    .warning("Gagal menulis audit BACKUP: " + e.getMessage());
        }
    }
}
