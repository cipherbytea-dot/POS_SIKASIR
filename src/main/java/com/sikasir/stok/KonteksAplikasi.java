package com.sikasir.stok;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.logging.Logger;

import com.sikasir.stok.dao.AuditLogDao;
import com.sikasir.stok.dao.UserDao;
import com.sikasir.stok.db.Koneksi;
import com.sikasir.stok.service.AuthService;
import com.sikasir.stok.service.SesiService;
import com.sikasir.stok.util.Preferensi;

/**
 * Konteks aplikasi desktop: satu koneksi bersama untuk layanan yang membutuhkannya
 * (AuthService) plus preferensi pengguna.
 *
 * <p>Koneksi bersama hanya dipakai dari worker (bukan EDT) dan ditutup saat jendela ditutup.
 * SesiService membuka koneksinya sendiri per operasi (pola backend yang sudah teruji).
 */
public final class KonteksAplikasi {

    private static final Logger LOG = Logger.getLogger(KonteksAplikasi.class.getName());

    private final Connection koneksi;
    private final AuthService auth;
    private final SesiService sesi;
    private final Preferensi preferensi;

    public KonteksAplikasi() {
        this.koneksi = Koneksi.buka();
        this.auth = new AuthService(new UserDao(koneksi), new AuditLogDao(koneksi));
        this.sesi = new SesiService();
        this.preferensi = new Preferensi();
    }

    public AuthService auth() {
        return auth;
    }

    public SesiService sesi() {
        return sesi;
    }

    public Preferensi preferensi() {
        return preferensi;
    }

    public void tutup() {
        try {
            koneksi.close();
        } catch (SQLException e) {
            LOG.warning("Gagal menutup koneksi utama: " + e.getMessage());
        }
    }
}
