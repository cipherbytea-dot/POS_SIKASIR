package com.sikasir.stok.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import com.sikasir.stok.dao.AuditLogDao;
import com.sikasir.stok.db.Koneksi;
import com.sikasir.stok.db.Skema;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BackupServiceTest {

    @TempDir
    Path tempDir;

    @Test
    @DisplayName("Backup menyalin database ke backup/sikasir-YYYYMMDD.db dan menulis audit BACKUP")
    void backupBerhasil() throws IOException, java.sql.SQLException {
        Path sumber = tempDir.resolve("sikasir.db");
        Files.write(sumber, "isi-database-contoh".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        Path dirBackup = tempDir.resolve("backup");
        Path dbAudit = tempDir.resolve("audit.db");
        try (Connection k = Koneksi.buka("jdbc:sqlite:" + dbAudit)) {
            Skema.inisialisasi(k);
        }

        BackupService service = new BackupService(sumber, dirBackup, () -> Koneksi.buka("jdbc:sqlite:" + dbAudit));
        Path hasil = service.backupSekarang();

        String namaHarapan = "sikasir-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + ".db";
        assertEquals(namaHarapan, hasil.getFileName().toString());
        assertEquals("isi-database-contoh", Files.readString(hasil));

        try (Connection k = Koneksi.buka("jdbc:sqlite:" + dbAudit)) {
            List<com.sikasir.stok.model.AuditLog> log = new AuditLogDao(k).terbaru(10);
            assertEquals(1, log.size());
            assertEquals("BACKUP", log.get(0).getAksi());
            assertTrue(log.get(0).getDetail().contains(namaHarapan));
        } catch (java.sql.SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    @Test
    @DisplayName("Backup gagal dengan pesan manusiawi bila database belum ada")
    void sumberTidakAda() {
        BackupService service = new BackupService(tempDir.resolve("tidak-ada.db"),
                tempDir.resolve("backup"), () -> Koneksi.buka("jdbc:sqlite:" + tempDir.resolve("audit.db")));
        ServiceException e = assertThrows(ServiceException.class, service::backupSekarang);
        assertTrue(e.getMessage().contains("belum ada"));
    }
}
