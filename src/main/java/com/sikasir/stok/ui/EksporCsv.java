package com.sikasir.stok.ui;

import java.awt.Component;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.filechooser.FileNameExtensionFilter;

import com.sikasir.stok.util.Csv;

/**
 * Simpan laporan sebagai CSV UTF-8 BOM dengan pemisah titik koma (PLAN §3.4 #8).
 *
 * <p>Berkas ditulis lokal; aplikasi offline-first tidak pernah mengunggah laporan ke layanan
 * luar. Pemanggil menampilkan toast hasil.
 */
public final class EksporCsv {

    private EksporCsv() {
        // kelas utilitas
    }

    /** Buka dialog simpan; mengembalikan true bila berkas berhasil ditulis. */
    public static boolean simpan(Component induk, String namaBawaan,
                                 List<String> header, List<List<String>> baris) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Simpan Laporan CSV");
        chooser.setSelectedFile(new File(namaBawaan));
        chooser.setFileFilter(new FileNameExtensionFilter("Berkas CSV (*.csv)", "csv"));
        if (chooser.showSaveDialog(induk) != JFileChooser.APPROVE_OPTION) {
            return false;
        }
        File tujuan = chooser.getSelectedFile();
        if (!tujuan.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".csv")) {
            tujuan = new File(tujuan.getParentFile(), tujuan.getName() + ".csv");
        }
        try {
            Files.writeString(tujuan.toPath(), Csv.dokumen(header, baris), StandardCharsets.UTF_8);
            return true;
        } catch (IOException e) {
            JOptionPane.showMessageDialog(induk, "Gagal menulis berkas CSV: " + e.getMessage(),
                    "Export CSV", JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }
}
