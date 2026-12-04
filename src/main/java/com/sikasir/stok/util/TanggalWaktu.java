package com.sikasir.stok.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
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
            DateTimeFormatter.ofPattern("d MMM yyyy", LOCALE_ID);
    private static final DateTimeFormatter FORMAT_JAM =
            DateTimeFormatter.ofPattern("HH:mm");

    private TanggalWaktu() {
        // kelas utilitas — tidak diinstansiasi
    }

    /** Tanggal hari ini, format {@code YYYY-MM-DD}. */
    public static String hariIni() {
        return LocalDate.now().format(FORMAT_TANGGAL_DB);
    }

    /** Timestamp saat ini, format {@code YYYY-MM-DD HH:MM:SS}. */
    public static String sekarang() {
        return LocalDateTime.now().format(FORMAT_WAKTU_DB);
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
