package com.sikasir.stok.util;

import java.util.List;

/**
 * Builder CSV untuk ekspor laporan.
 *
 * <p>Format (PLAN §3.4 #8): UTF-8 dengan BOM, pemisah titik koma {@code ;},
 * angka tanpa pemisah ribuan dan desimal koma — terbuka rapi di LibreOffice/Excel id-ID.
 */
public final class Csv {

    public static final String BOM = "\uFEFF";
    private static final String BARIS_BARU = "\r\n";

    private Csv() {
        // kelas utilitas — tidak diinstansiasi
    }

    /** Dokumen CSV lengkap dari header + baris data. */
    public static String dokumen(List<String> header, List<List<String>> baris) {
        StringBuilder sb = new StringBuilder(BOM);
        sb.append(gabung(header)).append(BARIS_BARU);
        for (List<String> barisData : baris) {
            sb.append(gabung(barisData)).append(BARIS_BARU);
        }
        return sb.toString();
    }

    /** Sel CSV: escape sesuai RFC 4180 (kutip dua kali bila mengandung ; " atau newline). */
    public static String sel(String nilai) {
        String v = nilai == null ? "" : nilai;
        if (v.contains(";") || v.contains("\"") || v.contains("\n") || v.contains("\r")) {
            return "\"" + v.replace("\"", "\"\"") + "\"";
        }
        return v;
    }

    /**
     * Uang (sen) sebagai angka polos tanpa pemisah ribuan dan dengan koma desimal,
     * mis. 145_000_00 sen -&gt; "1450000,00". Dua angka desimal selalu ditampilkan.
     */
    public static String rupiah(long sen) {
        boolean negatif = sen < 0;
        long abs = Math.abs(sen);
        String s = String.format(java.util.Locale.ROOT, "%d,%02d", abs / 100, abs % 100);
        return negatif ? "-" + s : s;
    }

    /** Bilangan bulat polos (stok, jumlah nota, dll.). */
    public static String angka(long n) {
        return Long.toString(n);
    }

    private static String gabung(List<String> nilai) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < nilai.size(); i++) {
            if (i > 0) {
                sb.append(';');
            }
            sb.append(sel(nilai.get(i)));
        }
        return sb.toString();
    }
}
