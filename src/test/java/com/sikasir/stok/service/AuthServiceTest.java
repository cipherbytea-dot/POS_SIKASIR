package com.sikasir.stok.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import com.sikasir.stok.dao.AuditLogDao;
import com.sikasir.stok.dao.UserDao;
import com.sikasir.stok.db.Koneksi;
import com.sikasir.stok.db.Skema;
import com.sikasir.stok.model.AuditLog;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AuthServiceTest {

    private Connection conn;
    private UserDao userDao;
    private AuditLogDao auditLogDao;
    private AtomicLong waktu;

    @BeforeEach
    void siapkan() {
        conn = Koneksi.buka("jdbc:sqlite::memory:");
        Skema.inisialisasi(conn);
        userDao = new UserDao(conn);
        auditLogDao = new AuditLogDao(conn);
        waktu = new AtomicLong(1_000_000L);
    }

    @AfterEach
    void bersihkan() throws SQLException {
        conn.close();
    }

    private AuthService auth() {
        return new AuthService(userDao, auditLogDao, waktu::get);
    }

    private List<AuditLog> auditGagal() {
        return auditLogDao.terbaru(50).stream()
                .filter(a -> a.getAksi().equals("LOGIN_GAGAL"))
                .toList();
    }

    @Test
    @DisplayName("Login kasir berhasil dengan PIN benar")
    void kasirBerhasil() {
        AuthService.HasilLogin hasil = auth().masukKasir("syamsu", "123456".toCharArray());
        assertTrue(hasil.berhasil());
        assertEquals("syamsu", hasil.pengguna().getUsername());
        assertEquals("KASIR", hasil.pengguna().getRole());
    }

    @Test
    @DisplayName("PIN salah ditolak dan dicatat sebagai LOGIN_GAGAL")
    void kasirPinSalah() {
        AuthService.HasilLogin hasil = auth().masukKasir("syamsu", "000000".toCharArray());
        assertFalse(hasil.berhasil());
        assertEquals(1, auditGagal().size());
        assertTrue(auditGagal().get(0).getDetail().contains("\"username\":\"syamsu\""));
    }

    @Test
    @DisplayName("Lockout 5x gagal → kunci 30 detik; PIN benar pun ditolak selama terkunci")
    void lockoutLimaKali() {
        AuthService auth = auth();
        for (int i = 0; i < 5; i++) {
            assertFalse(auth.masukKasir("syamsu", "000000".toCharArray()).berhasil());
        }
        AuthService.HasilLogin keenam = auth.masukKasir("syamsu", "123456".toCharArray());
        assertFalse(keenam.berhasil());
        assertTrue(keenam.pesan().contains("Terlalu banyak"));

        waktu.addAndGet(31_000); // lewat 30 detik
        assertTrue(auth.masukKasir("syamsu", "123456".toCharArray()).berhasil());
    }

    @Test
    @DisplayName("Login berhasil me-reset penghitung gagal")
    void suksesMeResetPenghitung() {
        AuthService auth = auth();
        for (int i = 0; i < 4; i++) {
            auth.masukKasir("syamsu", "000000".toCharArray());
        }
        assertTrue(auth.masukKasir("syamsu", "123456".toCharArray()).berhasil());
        // 4 kegagalan lagi belum mengunci (counter sudah direset)
        for (int i = 0; i < 4; i++) {
            assertFalse(auth.masukKasir("syamsu", "000000".toCharArray()).berhasil());
        }
        AuthService.HasilLogin hasil = auth.masukKasir("syamsu", "123456".toCharArray());
        assertTrue(hasil.berhasil());
    }

    @Test
    @DisplayName("Login pemilik: password + PIN; keduanya wajib benar")
    void pemilikButuhPasswordDanPin() {
        AuthService auth = auth();
        assertTrue(auth.masukPemilik("fulan", "pemilik123".toCharArray(), "654321".toCharArray()).berhasil());
        assertFalse(auth.masukPemilik("fulan", "salah".toCharArray(), "654321".toCharArray()).berhasil());
        assertFalse(auth.masukPemilik("fulan", "pemilik123".toCharArray(), "000000".toCharArray()).berhasil());
    }

    @Test
    @DisplayName("Akun kasir tidak bisa login lewat tab Owner dan sebaliknya")
    void peranHarusSesuaiTab() {
        AuthService auth = auth();
        assertFalse(auth.masukPemilik("syamsu", "apa pun".toCharArray(), "123456".toCharArray()).berhasil());
        assertFalse(auth.masukKasir("fulan", "654321".toCharArray()).berhasil());
    }

    @Test
    @DisplayName("Akun nonaktif ditolak")
    void akunNonaktifDitolak() {
        long idSyamsu = userDao.cariUsername("syamsu").orElseThrow().getId();
        userDao.setAktif(idSyamsu, false);
        AuthService.HasilLogin hasil = auth().masukKasir("syamsu", "123456".toCharArray());
        assertFalse(hasil.berhasil());
        assertTrue(hasil.pesan().contains("nonaktif"));
    }

    @Test
    @DisplayName("Ganti kata sandi: sandi lama wajib benar; minimal 8 karakter")
    void gantiSandi() {
        AuthService auth = auth();
        long fulan = userDao.cariUsername("fulan").orElseThrow().getId();

        assertThrows(ServiceException.class,
                () -> auth.gantiSandi(fulan, "salah".toCharArray(), "rahasia-baru".toCharArray()));
        assertThrows(ServiceException.class,
                () -> auth.gantiSandi(fulan, "pemilik123".toCharArray(), "pendek".toCharArray()));

        auth.gantiSandi(fulan, "pemilik123".toCharArray(), "rahasia-baru".toCharArray());
        assertTrue(auth.masukPemilik("fulan", "rahasia-baru".toCharArray(), "654321".toCharArray()).berhasil());
    }

    @Test
    @DisplayName("Ganti PIN: PIN lama wajib benar; PIN baru harus 6 digit angka")
    void gantiPin() {
        AuthService auth = auth();
        long syamsu = userDao.cariUsername("syamsu").orElseThrow().getId();

        assertThrows(ServiceException.class,
                () -> auth.gantiPin(syamsu, "000000".toCharArray(), "999888".toCharArray()));
        assertThrows(ServiceException.class,
                () -> auth.gantiPin(syamsu, "123456".toCharArray(), "12345".toCharArray()));
        assertThrows(ServiceException.class,
                () -> auth.gantiPin(syamsu, "123456".toCharArray(), "12a456".toCharArray()));

        auth.gantiPin(syamsu, "123456".toCharArray(), "999888".toCharArray());
        assertTrue(auth.masukKasir("syamsu", "999888".toCharArray()).berhasil());
    }

    @Test
    @DisplayName("Reset PIN oleh admin: tanpa PIN lama, tetap wajib 6 digit")
    void resetPin() {
        AuthService auth = auth();
        long syamsu = userDao.cariUsername("syamsu").orElseThrow().getId();

        assertThrows(ServiceException.class, () -> auth.resetPin(syamsu, "1234".toCharArray()));
        auth.resetPin(syamsu, "111000".toCharArray());
        assertTrue(auth.masukKasir("syamsu", "111000".toCharArray()).berhasil());
    }

    @Test
    @DisplayName("REGRESI: pemilik TIDAK boleh login tanpa password meski PIN benar")
    void pemilikTanpaPasswordDitolak() {
        AuthService auth = auth();
        assertFalse(auth.masukPemilik("fulan", null, "654321".toCharArray()).berhasil());
    }

    @Test
    @DisplayName("REGRESI: percobaan pada username tidak dikenal tidak mengunci pengguna asli")
    void usernameTidakDikenalTidakMengunciPenggunaAsli() {
        AuthService auth = auth();
        for (int i = 0; i < 8; i++) {
            assertFalse(auth.masukKasir("pengguna-gaib-" + i, "000000".toCharArray()).berhasil());
        }
        assertTrue(auth.masukKasir("syamsu", "123456".toCharArray()).berhasil());
    }

    @Test
    @DisplayName("Audit LOGIN_GAGAL meng-escape karakter JSON")
    void auditEscapeJson() {
        AuthService auth = auth();
        auth.masukKasir("aneh\"user", "000000".toCharArray());
        String detail = auditGagal().get(0).getDetail();
        assertTrue(detail.contains("aneh\\\"user"));
    }

    @Test
    @DisplayName("gantiSandi ditolak untuk akun tanpa password (kasir)")
    void gantiSandiAkunKasirDitolak() {
        AuthService auth = auth();
        long syamsu = userDao.cariUsername("syamsu").orElseThrow().getId();
        assertThrows(ServiceException.class,
                () -> auth.gantiSandi(syamsu, "apa pun".toCharArray(), "rahasia-baru".toCharArray()));
    }

    @Test
    @DisplayName("resetPin untuk user tidak dikenal melempar ServiceException")
    void resetPinUserTidakAda() {
        AuthService auth = auth();
        assertThrows(ServiceException.class, () -> auth.resetPin(9999L, "123456".toCharArray()));
    }

    @Test
    @DisplayName("Login username case-insensitive (input pengguna dinormalkan lowercase)")
    void loginCaseInsensitive() {
        AuthService auth = auth();
        assertTrue(auth.masukKasir("SYAMSU", "123456".toCharArray()).berhasil());
        assertTrue(auth.masukKasir("  Syamsu  ", "123456".toCharArray()).berhasil());
    }

    @Test
    @DisplayName("verifikasiPin untuk guard aksi sensitif")
    void verifikasiPinGuard() {
        AuthService auth = auth();
        long fulan = userDao.cariUsername("fulan").orElseThrow().getId();
        assertTrue(auth.verifikasiPin(fulan, "654321".toCharArray()));
        assertFalse(auth.verifikasiPin(fulan, "000000".toCharArray()));
    }
}
