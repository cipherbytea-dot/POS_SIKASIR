package com.sikasir.stok.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;
import java.util.logging.Logger;

/**
 * Preferensi kecil aplikasi di {@code data/preferensi.properties}.
 *
 * <p>Saat ini hanya menyimpan username terakhir ("Ingat perangkat ini"). Kredensial
 * TIDAK PERNAH disimpan di sini — hanya nama pengguna (PLAN §5).
 * Pemanggil wajib menjalankan berkas-IO ini di luar EDT.
 */
public final class Preferensi {

    private static final Logger LOG = Logger.getLogger(Preferensi.class.getName());
    private static final Path BERKAS = Path.of("data", "preferensi.properties");
    private static final String KUNCI_USERNAME = "username_terakhir";

    private final Properties properti = new Properties();

    public Preferensi() {
        if (Files.isRegularFile(BERKAS)) {
            try (InputStream masuk = Files.newInputStream(BERKAS)) {
                properti.load(masuk);
            } catch (IOException e) {
                LOG.warning("Gagal membaca data/preferensi.properties: " + e.getMessage());
            }
        }
    }

    /** Username terakhir yang diingat, atau string kosong bila tidak ada. */
    public String ambilUsername() {
        return properti.getProperty(KUNCI_USERNAME, "");
    }

    public void simpanUsername(String username) {
        properti.setProperty(KUNCI_USERNAME, username == null ? "" : username.trim());
        tulis();
    }

    public void hapusUsername() {
        properti.remove(KUNCI_USERNAME);
        tulis();
    }

    private void tulis() {
        // Tulis ke berkas sementara lalu pindah atomik, agar crash di tengah tidak meninggalkan
        // berkas properties terpotong (kalau tetap gagal, preferensi lenyap dengan aman + log).
        Path sementara = BERKAS.resolveSibling(BERKAS.getFileName() + ".tmp");
        try {
            Files.createDirectories(BERKAS.getParent());
            try (OutputStream keluar = Files.newOutputStream(sementara)) {
                properti.store(keluar, "Preferensi SIKASIR-STOK (hanya username, tanpa kredensial)");
            }
            try {
                Files.move(sementara, BERKAS,
                        StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(sementara, BERKAS, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            // Preferensi bersifat kenyamanan; kegagalan menulis tidak boleh menggagalkan login.
            LOG.warning("Gagal menulis data/preferensi.properties: " + e.getMessage());
        }
    }
}
