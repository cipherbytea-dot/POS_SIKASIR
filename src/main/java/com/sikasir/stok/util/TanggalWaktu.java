package com.sikasir.stok.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;

/**
 * Util tanggal/waktu. Format penyimpanan di DB: tanggal murni {@code YYYY-MM-DD},
 * timestamp {@code YYYY-MM-DD HH:MM:SS}. Format tampilan: {@code 10 Nov 2026} dan {@code 14:32}.
 */
public final class TanggalWaktu {

    public static final DateTimeFormatter FORMAT_TANGGAL_DB = DateTimeFormatter.ISO_LOCAL_DATE;
    public static final DateTimeFormatter FORMAT_WAKTU_DB =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final Locale LOCALE_ID = Locale.forLanguageTag("id-ID");
    private static final DateTimeFormatter FORMAT_TANGGAL_ID =
            DateTimeFormatter.ofPattern("dd MMM yyyy", LOCALE_ID);
    private static final DateTimeFormatter FORMAT_JAM =
            DateTimeFormatter.ofPattern("HH:mm");

    private TanggalWaktu() {
        // kelas utilitas — tidak diinstansiasi
    }

    /**
     * Sumber tanggal tunggal aplikasi. Properti sistem {@code sikasir.tanggal} hanya dipakai
     * harness tangkapan layar/test agar pratinjau memakai tanggal foto acuan; produksi tidak
     * pernah menyetelnya sehingga selalu memakai tanggal sistem.
     */
    public static LocalDate tanggalSekarang() {
        String uji = System.getProperty("sikasir.tanggal");
        return uji == null || uji.isBlank() ? LocalDate.now() : LocalDate.parse(uji);
    }

    /** Sumber jam tunggal aplikasi; override {@code sikasir.jam} hanya untuk harness/test. */
    public static LocalTime waktuSekarang() {
        String uji = System.getProperty("sikasir.jam");
        return uji == null || uji.isBlank() ? LocalTime.now() : LocalTime.parse(uji);
    }

    /** Tanggal + jam saat ini (mengikuti override harness bila ada). */
    public static LocalDateTime sekarangLengkap() {
        return LocalDateTime.of(tanggalSekarang(), waktuSekarang());
    }

    /** Tanggal hari ini, format {@code YYYY-MM-DD}. */
    public static String hariIni() {
        return tanggalSekarang().format(FORMAT_TANGGAL_DB);
    }

    /** Timestamp saat ini, format {@code YYYY-MM-DD HH:MM:SS}. */
    public static String sekarang() {
        return sekarangLengkap().format(FORMAT_WAKTU_DB);
    }

    /** "2026-11-10" -> "10 Nov 2026"; input tidak valid dikembalikan apa adanya. */
    public static String formatTanggalIndonesia(String tanggalIso) {
        try {
            return LocalDate.parse(tanggalIso, FORMAT_TANGGAL_DB).format(FORMAT_TANGGAL_ID);
        } catch (DateTimeParseException | NullPointerException e) {
            return String.valueOf(tanggalIso);
        }
    }

    /** "2026-11-10 14:32:05" -> "14:32"; input tidak valid dikembalikan apa adanya. */
    public static String formatJam(String waktuIso) {
        try {
            return LocalDateTime.parse(waktuIso, FORMAT_WAKTU_DB).format(FORMAT_JAM);
        } catch (DateTimeParseException | NullPointerException e) {
            return String.valueOf(waktuIso);
        }
    }
}
