package com.sikasir.stok;

import java.util.logging.Logger;

import javax.swing.SwingUtilities;

import com.sikasir.stok.db.DbException;
import com.sikasir.stok.db.Skema;
import com.sikasir.stok.ui.JendelaUtama;
import com.sikasir.stok.ui.Tema;

/**
 * Titik masuk aplikasi SIKASIR-STOK.
 *
 * <p>Urutan: siapkan database (idempoten), pasang tema FlatLaf, buka konteks aplikasi,
 * lalu tampilkan jendela utama (kartu login L01) di EDT.
 */
public final class Main {

    private static final Logger LOG = Logger.getLogger(Main.class.getName());

    private Main() {
        // kelas utilitas — tidak diinstansiasi
    }

    public static void main(String[] args) {
        try {
            Skema.inisialisasi();
            Tema.pasang();
            KonteksAplikasi konteks = new KonteksAplikasi();
            String usernameTerakhir = konteks.preferensi().ambilUsername();
            SwingUtilities.invokeLater(() -> new JendelaUtama(konteks, usernameTerakhir).setVisible(true));
            LOG.info("SIKASIR-STOK v1.0.0 — aplikasi siap (data/sikasir.db).");
        } catch (DbException e) {
            LOG.severe("Gagal menyiapkan database: " + e.getMessage());
            System.exit(1);
        }
    }
}
