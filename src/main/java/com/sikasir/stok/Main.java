package com.sikasir.stok;

import java.util.logging.Logger;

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
        LOG.info("SIKASIR-STOK v1.0.0 — bootstrap backend (UI dibangun pada Fase 4).");
    }
}
