package com.sikasir.stok.service;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

import com.sikasir.stok.dao.AuditLogDao;
import com.sikasir.stok.dao.UserDao;
import com.sikasir.stok.model.AuditLog;
import com.sikasir.stok.model.User;
import com.sikasir.stok.util.HashUtil;
import com.sikasir.stok.util.TanggalWaktu;

/**
 * Autentikasi dan kredensial pengguna.
 *
 * <p>Aturan (AGENTS.md / PLAN.md F2.1):
 * <ul>
 *   <li>PBKDF2 + salt unik per akun, verifikasi konstant-time (lihat {@link HashUtil}).</li>
 *   <li>Lockout 5 kali gagal → kunci 30 detik. State HANYA di memori (per username terdaftar),
 *       hilang saat aplikasi ditutup; tidak pernah ditulis ke database. Username tidak dikenal
 *       tidak menambah map lockout (mencegah pertumbuhan tak terbatas), tapi tetap dicatat di audit.</li>
 *   <li>Kegagalan login dicatat ke audit_log (aksi LOGIN_GAGAL).</li>
 * </ul>
 */
public class AuthService {

    public static final int MAKS_PERCOBAAN = 5;
    public static final long KUNCI_MILIS = 30_000;

    private final UserDao userDao;
    private final AuditLogDao auditLogDao;
    private final LongSupplier waktuMillis;

    /** state lockout in-memory; kunci = username ter-normalisasi (trim + lowercase) */
    private final Map<String, PercobaanGagal> percobaanGagal = new ConcurrentHashMap<>();

    public AuthService(UserDao userDao, AuditLogDao auditLogDao) {
        this(userDao, auditLogDao, System::currentTimeMillis);
    }

    /** Hash tiruan agar waktu verifikasi setara untuk username yang tidak terdaftar (anti enumerasi timing). */
    private static final String HASH_DUMMY = HashUtil.hash("hash-tiruan-untuk-timing".toCharArray());

    /** Konstruktor paket-privat untuk pengujian (injeksi jam palsu). */
    AuthService(UserDao userDao, AuditLogDao auditLogDao, LongSupplier waktuMillis) {
        this.userDao = userDao;
        this.auditLogDao = auditLogDao;
        this.waktuMillis = waktuMillis;
    }

    /** Hasil login untuk UI: berhasil + pengguna, atau gagal + pesan manusiawi. */
    public record HasilLogin(boolean berhasil, User pengguna, String pesan) {
        static HasilLogin ok(User pengguna) {
            return new HasilLogin(true, pengguna, null);
        }

        static HasilLogin gagal(String pesan) {
            return new HasilLogin(false, null, pesan);
        }
    }

    /** Login tab KASIR: verifikasi role KASIR + PIN 6 digit. */
    public HasilLogin masukKasir(String username, char[] pin) {
        return masuk(username, "KASIR", null, pin);
    }

    /** Login tab OWNER (PEMILIK): verifikasi role PEMILIK + password + PIN. */
    public HasilLogin masukPemilik(String username, char[] password, char[] pin) {
        return masuk(username, "PEMILIK", password, pin);
    }

    /** Verifikasi PIN untuk aksi sensitif (void, tutup sesi). Tanpa lockout & tanpa audit — caller menentukan konteksnya. */
    public boolean verifikasiPin(long userId, char[] pin) {
        Optional<User> user = userDao.cariId(userId);
        if (user.isEmpty() || !user.get().isAktif() || pin == null) {
            return false;
        }
        return HashUtil.verifikasi(pin, user.get().getPinHash());
    }

    /** Ganti kata sandi (verifikasi sandi lama). Hanya untuk akun yang punya password (PEMILIK). */
    public void gantiSandi(long userId, char[] sandiLama, char[] sandiBaru) {
        User user = userDao.cariId(userId)
                .orElseThrow(() -> new ServiceException("Pengguna tidak ditemukan."));
        if (user.getPasswordHash() == null) {
            throw new ServiceException("Akun ini tidak memakai kata sandi.");
        }
        if (sandiLama == null || !HashUtil.verifikasi(sandiLama, user.getPasswordHash())) {
            throw new ServiceException("Kata sandi lama salah.");
        }
        if (sandiBaru == null || sandiBaru.length < 8) {
            throw new ServiceException("Kata sandi baru minimal 8 karakter.");
        }
        userDao.gantiSandi(userId, HashUtil.hash(sandiBaru));
    }

    /** Ganti PIN (verifikasi PIN lama). PIN wajib tepat 6 digit angka. */
    public void gantiPin(long userId, char[] pinLama, char[] pinBaru) {
        User user = userDao.cariId(userId)
                .orElseThrow(() -> new ServiceException("Pengguna tidak ditemukan."));
        if (pinLama == null || !HashUtil.verifikasi(pinLama, user.getPinHash())) {
            throw new ServiceException("PIN lama salah.");
        }
        validasiPin(pinBaru);
        userDao.gantiPin(userId, HashUtil.hash(pinBaru));
    }

    /**
     * Reset PIN tanpa PIN lama — HANYA boleh dipanggil setelah otorisasi peran
     * (mis. oleh PEMILIK lewat Kelola Pengguna). Validasi tetap 6 digit angka.
     */
    public void resetPin(long userId, char[] pinBaru) {
        if (userDao.cariId(userId).isEmpty()) {
            throw new ServiceException("Pengguna tidak ditemukan.");
        }
        validasiPin(pinBaru);
        userDao.gantiPin(userId, HashUtil.hash(pinBaru));
    }

    private HasilLogin masuk(String username, String peranDiharapkan, char[] password, char[] pin) {
        String nama = username == null ? "" : username.trim();
        String kunci = nama.toLowerCase(Locale.ROOT);
        long sekarang = waktuMillis.getAsLong();

        PercobaanGagal status = percobaanGagal.get(kunci);
        if (status != null && status.terkunciSampai > sekarang) {
            long sisaDetik = (status.terkunciSampai - sekarang + 999) / 1000;
            catatGagal(null, nama, "terkunci");
            return HasilLogin.gagal("Terlalu banyak percobaan gagal. Coba lagi dalam " + sisaDetik + " detik.");
        }

        // pencarian case-insensitive: username disimpan lowercase (F2.2 wajib menormalkan), input pengguna di-lowercase di sini
        Optional<User> userOpt = nama.isEmpty() ? Optional.empty() : userDao.cariUsername(nama.toLowerCase(Locale.ROOT));
        if (userOpt.isEmpty()) {
            // Samakan waktu dengan jalur user-terdaftar agar keberadaan username tidak bisa dibedakan dari timing;
            // percobaan terhadap username tidak dikenal TIDAK dihitung lockout (peta hanya untuk akun yang ada).
            if (pin != null) {
                HashUtil.verifikasi(pin, HASH_DUMMY);
            }
            catatGagal(null, nama, "pengguna_tidak_ada");
            return HasilLogin.gagal(pesanKredensialSalah(peranDiharapkan));
        }

        boolean cocok = false;
        {
            User u = userOpt.get();
            if (!u.isAktif()) {
                catatGagal(u.getId(), nama, "akun_nonaktif");
                return HasilLogin.gagal("Akun nonaktif. Hubungi pemilik.");
            }
            if (!u.getRole().equals(peranDiharapkan)) {
                catatGagal(u.getId(), nama, "peran_tidak_sesuai");
                String tab = "PEMILIK".equals(peranDiharapkan) ? "Owner (Pemilik)" : "Kasir";
                return HasilLogin.gagal("Akun ini bukan akun " + tab + ". Gunakan tab yang sesuai.");
            }
            // Pemilik: password WAJIB + PIN; Kasir: PIN saja (password diabaikan, harus null)
            boolean sandiOk;
            if (u.getPasswordHash() == null) {
                sandiOk = (password == null);
            } else {
                sandiOk = password != null && HashUtil.verifikasi(password, u.getPasswordHash());
            }
            boolean pinOk = pin != null && HashUtil.verifikasi(pin, u.getPinHash());
            cocok = sandiOk && pinOk;
        }

        if (!cocok) {
            catatGagal(userOpt.map(User::getId).orElse(null), nama, "kredensial_salah");
            return gagalDanHitungKunci(kunci, sekarang, peranDiharapkan);
        }

        percobaanGagal.remove(kunci);
        return HasilLogin.ok(userOpt.get());
    }

    private HasilLogin gagalDanHitungKunci(String kunci, long sekarang, String peran) {
        PercobaanGagal status = percobaanGagal.compute(kunci, (k, lama) -> {
            // mulai hitungan baru bila belum pernah ada, atau kunci sebelumnya sudah kedaluwarsa
            boolean mulaiBaru = lama == null || (lama.terkunciSampai != 0 && lama.terkunciSampai <= sekarang);
            int jumlah = mulaiBaru ? 1 : lama.jumlah + 1;
            long terkunciSampai = jumlah >= MAKS_PERCOBAAN ? sekarang + KUNCI_MILIS : 0L;
            return new PercobaanGagal(jumlah, terkunciSampai);
        });
        if (status.terkunciSampai > sekarang) {
            long sisaDetik = (status.terkunciSampai - sekarang + 999) / 1000;
            return HasilLogin.gagal("Terlalu banyak percobaan gagal. Akun dikunci " + sisaDetik + " detik.");
        }
        return HasilLogin.gagal(pesanKredensialSalah(peran));
    }

    private static String pesanKredensialSalah(String peran) {
        return "PEMILIK".equals(peran)
                ? "Username, kata sandi, atau PIN salah."
                : "Username atau PIN salah.";
    }

    private void validasiPin(char[] pin) {
        if (pin == null || pin.length != 6) {
            throw new ServiceException("PIN harus tepat 6 digit angka.");
        }
        for (char c : pin) {
            if (!Character.isDigit(c)) {
                throw new ServiceException("PIN harus tepat 6 digit angka.");
            }
        }
    }

    private void catatGagal(Long userId, String username, String alasan) {
        AuditLog log = new AuditLog();
        log.setWaktu(TanggalWaktu.sekarang());
        log.setUserId(userId);
        log.setAksi("LOGIN_GAGAL");
        log.setEntitas("users");
        log.setDetail("{\"username\":\"" + escJson(username) + "\",\"alasan\":\"" + escJson(alasan) + "\"}");
        try {
            auditLogDao.insert(log);
        } catch (RuntimeException e) {
            // audit gagal tidak boleh melumpuhkan alur login; kesalahan tetap tercatat di log aplikasi
            java.util.logging.Logger.getLogger(AuthService.class.getName())
                    .warning("Gagal menulis audit LOGIN_GAGAL: " + e.getMessage());
        }
    }

    private static String escJson(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(s.length() + 16);
        for (char c : s.toCharArray()) {
            switch (c) {
                case '\\' -> sb.append("\\\\");
                case '"' -> sb.append("\\\"");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.toString();
    }

    private record PercobaanGagal(int jumlah, long terkunciSampai) {
    }
}
