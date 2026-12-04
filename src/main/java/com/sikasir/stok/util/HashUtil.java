package com.sikasir.stok.util;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.security.GeneralSecurityException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Hash kata sandi/PIN dengan PBKDF2 bawaan JDK.
 *
 * <p>Format tersimpan: {@code pbkdf2$<iterasi>$<salt-base64>$<hash-base64>}.
 * Salt unik per akun; verifikasi dilakukan perbandingan konstant-time.
 * Ribuan iterasi disengaja agar brute-force mahal.
 */
public final class HashUtil {

    public static final int ITERASI_BAWAAN = 120_000;
    private static final int PANJANG_SALT = 16;
    private static final int PANJANG_KUNCI_BIT = 256;
    private static final String ALGORITMA = "PBKDF2WithHmacSHA256";
    private static final SecureRandom RNG = new SecureRandom();
    private static final String PREFIX = "pbkdf2";

    private HashUtil() {
        // kelas utilitas — tidak diinstansiasi
    }

    /** Menghasilkan hash PBKDF2 dengan salt acak baru. */
    public static String hash(char[] sandi) {
        byte[] salt = new byte[PANJANG_SALT];
        RNG.nextBytes(salt);
        byte[] hash = pbkdf2(sandi, salt, ITERASI_BAWAAN);
        return String.join("$", PREFIX, String.valueOf(ITERASI_BAWAAN),
                Base64.getEncoder().encodeToString(salt),
                Base64.getEncoder().encodeToString(hash));
    }

    /** Verifikasi konstant-time; mengembalikan false untuk format tersimpan yang rusak. */
    public static boolean verifikasi(char[] sandi, String tersimpan) {
        if (tersimpan == null) {
            return false;
        }
        try {
            String[] bagian = tersimpan.split("\\$");
            if (bagian.length != 4 || !PREFIX.equals(bagian[0])) {
                return false;
            }
            int iterasi = Integer.parseInt(bagian[1]);
            byte[] salt = Base64.getDecoder().decode(bagian[2]);
            byte[] diharapkan = Base64.getDecoder().decode(bagian[3]);
            byte[] aktual = pbkdf2(sandi, salt, iterasi);
            return MessageDigest.isEqual(diharapkan, aktual);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static byte[] pbkdf2(char[] sandi, byte[] salt, int iterasi) {
        PBEKeySpec spesifikasi = new PBEKeySpec(sandi, salt, iterasi, PANJANG_KUNCI_BIT);
        try {
            SecretKeyFactory pabrik = SecretKeyFactory.getInstance(ALGORITMA);
            return pabrik.generateSecret(spesifikasi).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("PBKDF2 tidak tersedia di runtime ini", e);
        } finally {
            spesifikasi.clearPassword();
        }
    }
}
