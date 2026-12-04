package com.sikasir.stok;

import java.util.logging.Logger;

import com.sikasir.stok.db.DbException;
import com.sikasir.stok.db.Skema;

/**
 * Titik masuk aplikasi SIKASIR-STOK.
 *
 * <p>Selama Fase 1 (backend), kelas ini hanya mem-bootstrap database.
 * Antarmuka pengguna (Swing) dibangun pada Fase 4 sesuai ui-referensi/.
 */
public final class Main {

    private static final Logger LOG = Logger.getLogger(Main.class.getName());

    private Main() {
        // kelas utilitas — tidak diinstansiasi
    }

    public static void main(String[] args) {
        try {
            Skema.inisialisasi();
            LOG.info("SIKASIR-STOK v1.0.0 — database siap (data/sikasir.db). UI menyusul pada Fase 4.");
        } catch (DbException e) {
            LOG.severe("Gagal menyiapkan database: " + e.getMessage());
            System.exit(1);
        }
    }
}
