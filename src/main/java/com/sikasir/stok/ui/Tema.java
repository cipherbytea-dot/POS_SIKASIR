package com.sikasir.stok.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.font.TextAttribute;
import java.util.Map;

import javax.swing.UIManager;

import com.formdev.flatlaf.FlatLightLaf;

/**
 * Token desain SIKASIR-STOK (PLAN §3.5).
 *
 * <p>Nilai warna diambil langsung dari foto acuan {@code ui-referensi/} (foto menang atas teks).
 * Satuan ukuran huruf memakai poin (1 pt = 1,333 px pada DPI 96) agar tinggi teks setara foto.
 *
 * <p><b>Skala global:</b> foto acuan berasal dari kanvas ~1506 px. Pada layar lebih lebar
 * (mis. 1920x1080 @96 dpi) komponen akan tampak terlalu kecil bila dipakai mentah, sehingga
 * seluruh ukuran (huruf dan piksel) dikalikan {@link #SKALA} agar tampil proporsional seperti
 * foto saat dilihat full-screen. Override dengan {@code -Dsikasir.skala=1.0} (dipakai harness
 * tangkapan layar untuk pembanding pixel-perfect dengan foto pada resolusi yang sama).
 */
public final class Tema {

    // ---------- Warna ----------
    public static final Color AKSEN = new Color(0x2161C7);
    public static final Color AKSEN_GELAP = new Color(0x1B57B5);
    public static final Color AKSEN_LEMBUT = new Color(0xE7EEFB);
    /** Latar chip sesi di bar atas — satu tingkat lebih terang daripada item menu aktif. */
    public static final Color AKSEN_LEMBUT_TERANG = new Color(0xE9EFFB);
    public static final Color LATAR = new Color(0xF0F2F5);
    public static final Color LATAR_MASUK = new Color(0xF7FAFC);
    public static final Color GARIS_GRID = new Color(0xEDF0F4);
    public static final Color PERMUKAAN = new Color(0xFFFFFF);
    public static final Color PERMUKAAN_LEMBUT = new Color(0xF7FAFC);
    public static final Color GARIS = new Color(0xEAEBEE);
    public static final Color GARIS_TERANG = new Color(0xE9EBED);
    public static final Color GARIS_KARTU = new Color(0xEEEFF1);
    public static final Color TEKS = new Color(0x1E222A);
    public static final Color TEKS_LEMBUT = new Color(0x5B626F);
    public static final Color TEKS_REDUP = new Color(0x6B7280);
    public static final Color SUKSES = new Color(0x006400);
    public static final Color SUKSES_TERANG = new Color(0x15803D);
    public static final Color BAHAYA = new Color(0xDC2626);
    public static final Color KUNING = new Color(0xB45309);
    /** Amber tua khusus teks/ikon baris peringatan Dashboard (foto acuan #795301). */
    public static final Color KUNING_TUA = new Color(0x795301);
    public static final Color KUNING_LEMBUT = new Color(0xFDF3D6);
    public static final Color KUNING_GARIS = new Color(0xFAEFD1);
    public static final Color HIJAU_LEMBUT = new Color(0xE5F1E5);
    public static final Color HIJAU_GARIS = new Color(0xCDE7CD);
    public static final Color MERAH_LEMBUT = new Color(0xFCEAEA);
    public static final Color MERAH_GARIS = new Color(0xFBE5E5);
    public static final Color BIRU_LEMBUT = new Color(0xE7EEFB);
    public static final Color ABU_LEMBUT = new Color(0xF1F3F6);
    /** Latar baris peringatan pada foto lebih pudar daripada chip/KPI senada. */
    public static final Color BARIS_MERAH = new Color(0xFEF6F6);
    public static final Color BARIS_KUNING = new Color(0xFEFBEE);
    public static final Color GARIS_TABEL = new Color(0xEFF1F4);

    // ---------- Huruf (poin) ----------
    public static final float HURUF_MEREK = 12f;
    public static final float HURUF_JUDUL_KARTU = 18.25f;
    public static final float HURUF_SUBJUDUL = 10.5f;
    public static final float HURUF_LABEL = 10f;
    public static final float HURUF_ISI = 11.25f;
    public static final float HURUF_TOMBOL = 11f;
    public static final float HURUF_KECIL = 9f;
    public static final float HURUF_KAKI = 9f;
    public static final float HURUF_MENU = 11f;
    public static final float HURUF_SEKSI = 8f;

    // ---------- Skala global UI ----------
    /** Faktor skala seluruh UI; lihat javadoc kelas. */
    public static final double SKALA = hitungSkala();

    private static final String KELUARGA = pilihKeluarga("Noto Sans");
    /**
     * Keluarga untuk teks tebal. Foto acuan memakai ketebalan semibold (600), bukan bold (700);
     * memakai keluarga SemiBold tersendiri menjaga bobot huruf tetap sama tanpa sintesis ganda.
     */
    private static final String KELUARGA_TEBAL = pilihKeluarga("Noto Sans SemiBold");

    private Tema() {
        // kelas utilitas — tidak diinstansiasi
    }

    private static double hitungSkala() {
        String override = System.getProperty("sikasir.skala");
        if (override != null && !override.isBlank()) {
            try {
                return Double.parseDouble(override.trim());
            } catch (NumberFormatException e) {
                // nilai tidak valid — jatuh ke perhitungan otomatis di bawah
            }
        }
        double lebarLayar = GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getMaximumWindowBounds().width;
        return Math.max(1.0, Math.min(1.5, lebarLayar / 1506.0));
    }

    /** Skalakan nilai piksel (dari satuan kanvas foto) ke ukuran layar aktual. */
    public static int skala(double px) {
        return (int) Math.round(px * SKALA);
    }

    /** Keluarga huruf yang diminta bila tersedia, jika tidak jatuh ke font logis sistem. */
    private static String pilihKeluarga(String diminta) {
        for (String nama : GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()) {
            if (diminta.equalsIgnoreCase(nama)) {
                return nama;
            }
        }
        return "Noto Sans".equals(diminta) ? Font.SANS_SERIF : pilihKeluarga("Noto Sans");
    }

    /**
     * Huruf tema; {@code ukuran} dalam poin pada kanvas foto, otomatis dikalikan {@link #SKALA}.
     *
     * <p>Gaya {@link Font#BOLD} dipetakan ke keluarga SemiBold (bila ada) dengan gaya PLAIN,
     * karena keluarga tersebut sudah membawa ketebalan 600 — memaksakan BOLD akan menebalkannya
     * dua kali dan membuat teks tampak lebih berat daripada foto.
     */
    public static Font huruf(int gaya, float ukuran) {
        boolean tebal = (gaya & Font.BOLD) != 0;
        String keluarga = tebal ? KELUARGA_TEBAL : KELUARGA;
        int gayaAkhir = tebal && KELUARGA_TEBAL.equals(KELUARGA) ? Font.BOLD : Font.PLAIN;
        return new Font(keluarga, gayaAkhir, 12).deriveFont(ukuran * (float) SKALA);
    }

    /** Huruf tema dengan jarak antarhuruf (tracking) — dipakai label seksi & tombol kapital. */
    public static Font hurufBerspasi(int gaya, float ukuran, float tracking) {
        return huruf(gaya, ukuran).deriveFont(Map.of(TextAttribute.TRACKING, tracking));
    }

    /** Pasang FlatLaf + default huruf/warna global. Wajib dipanggil sebelum komponen dibuat. */
    public static void pasang() {
        FlatLightLaf.setup();
        UIManager.put("defaultFont", huruf(Font.PLAIN, 10f));
        UIManager.put("OptionPane.messageFont", huruf(Font.PLAIN, 10f));
        UIManager.put("OptionPane.buttonFont", huruf(Font.BOLD, 10f));
        UIManager.put("Component.focusWidth", 0);
        UIManager.put("CheckBox.icon.style", "filled");
    }
}
