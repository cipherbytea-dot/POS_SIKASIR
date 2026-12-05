package com.sikasir.stok.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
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

    private Path siapkanSumber() {
        Path sumber = tempDir.resolve("sikasir.db");
        try (Connection k = Koneksi.buka("jdbc:sqlite:" + sumber)) {
            Skema.inisialisasi(k); // skema + seed akun (fulan, syamsu)
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
        return sumber;
    }

    @Test
    @DisplayName("Backup menghasilkan salinan SQLite yang valid dan audit BACKUP tercatat")
    void backupBerhasil() {
        Path sumber = siapkanSumber();
        Path dirBackup = tempDir.resolve("backup");
        BackupService service = new BackupService(sumber, dirBackup,
                () -> Koneksi.buka("jdbc:sqlite:" + sumber));

        Path hasil = service.backupSekarang();

        String namaHarapan = "sikasir-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + ".db";
        assertEquals(namaHarapan, hasil.getFileName().toString());
        assertTrue(Files.isRegularFile(hasil));
        // salinan harus berupa SQLite valid yang berisi data seed
        try (Connection k = Koneksi.buka("jdbc:sqlite:" + hasil);
             var ps = k.prepareStatement("SELECT COUNT(*) FROM users");
             var rs = ps.executeQuery()) {
            assertTrue(rs.next());
            assertEquals(2, rs.getInt(1));
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
        // audit BACKUP tercatat di database sumber
        try (Connection k = Koneksi.buka("jdbc:sqlite:" + sumber)) {
            List<com.sikasir.stok.model.AuditLog> log = new AuditLogDao(k).terbaru(10);
            assertEquals(1, log.size());
            assertEquals("BACKUP", log.get(0).getAksi());
            assertTrue(log.get(0).getDetail().contains(namaHarapan));
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    @Test
    @DisplayName("Backup kedua pada hari yang sama menimpa berkas lama tanpa error")
    void backupDuaKali() {
        Path sumber = siapkanSumber();
        Path dirBackup = tempDir.resolve("backup");
        BackupService service = new BackupService(sumber, dirBackup,
                () -> Koneksi.buka("jdbc:sqlite:" + sumber));

        Path pertama = service.backupSekarang();
        Path kedua = service.backupSekarang();
        assertEquals(pertama, kedua);
    }

    @Test
    @DisplayName("Backup gagal dengan pesan manusiawi bila database belum ada")
    void sumberTidakAda() {
        BackupService service = new BackupService(tempDir.resolve("tidak-ada.db"),
                tempDir.resolve("backup"),
                () -> Koneksi.buka("jdbc:sqlite:" + tempDir.resolve("audit.db")));
        ServiceException e = assertThrows(ServiceException.class, service::backupSekarang);
        assertTrue(e.getMessage().contains("belum ada"));
    }
}
