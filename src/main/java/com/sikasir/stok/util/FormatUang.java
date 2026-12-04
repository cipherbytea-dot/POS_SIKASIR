package com.sikasir.stok.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Locale;

/**
 * Format tampilan uang dan satu-satunya titik pembulatan division.
 *
 * <p>Seluruh uang di aplikasi disimpan sebagai <b>sen (long)</b>. Pembagian uang
 * SELALU lewat {@link #bagiSen(long, long)}: dihitung dalam rupiah dengan
 * {@code BigDecimal} scale 2 HALF_UP, lalu dikalikan 100 kembali menjadi sen.
 * Dilarang menerapkan scale pada satuan sen dan dilarang float/double.
 */
public final class FormatUang {

    private static final Locale LOCALE_ID = Locale.forLanguageTag("id-ID");

    private FormatUang() {
        // kelas utilitas — tidak diinstansiasi
    }

    /** Mis. 1200000 -> "Rp 12.000"; 123456 -> "Rp 1.234,56"; -1200000 -> "-Rp 12.000". */
    public static String format(long sen) {
        boolean negatif = sen < 0;
        long abs = Math.abs(sen);
        long rupiah = abs / 100;
        long sisaSen = abs % 100;

        NumberFormat formatAngka = NumberFormat.getInstance(LOCALE_ID);
        formatAngka.setGroupingUsed(true);
        formatAngka.setMaximumFractionDigits(0);
        String teks = "Rp " + formatAngka.format(rupiah);
        if (sisaSen != 0) {
            teks += String.format(LOCALE_ID, ",%02d", sisaSen);
        }
        return negatif ? "-" + teks : teks;
    }

    /**
     * Pembagian uang dengan pembulatan tunggal: rupiah HALF_UP scale 2, lalu ×100 ke sen.
     * Contoh: bagiSen(20_880_000, 84) == 248_571 (patokan HPP moving average).
     */
    public static long bagiSen(long pembilangSen, long penyebut) {
        if (penyebut == 0) {
            throw new IllegalArgumentException("Pembagi tidak boleh nol");
        }
        BigDecimal rupiah = BigDecimal.valueOf(pembilangSen, 2); // sen -> rupiah
        BigDecimal hasil = rupiah.divide(BigDecimal.valueOf(penyebut), 2, RoundingMode.HALF_UP);
        return hasil.movePointRight(2).longValueExact();
    }
}
