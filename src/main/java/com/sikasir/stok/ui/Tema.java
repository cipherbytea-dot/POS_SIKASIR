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
 */
public final class Tema {

    // ---------- Warna ----------
    public static final Color AKSEN = new Color(0x2161C7);
    public static final Color AKSEN_GELAP = new Color(0x1B57B5);
    public static final Color AKSEN_LEMBUT = new Color(0xE7EEFB);
    public static final Color LATAR = new Color(0xF0F2F5);
    public static final Color LATAR_MASUK = new Color(0xF7FAFC);
    public static final Color GARIS_GRID = new Color(0xEDF0F4);
    public static final Color PERMUKAAN = new Color(0xFFFFFF);
    public static final Color PERMUKAAN_LEMBUT = new Color(0xF7FAFC);
    public static final Color GARIS = new Color(0xE3E5E9);
    public static final Color GARIS_TERANG = new Color(0xE9EBED);
    public static final Color GARIS_KARTU = new Color(0xE7E9ED);
    public static final Color TEKS = new Color(0x1E222A);
    public static final Color TEKS_LEMBUT = new Color(0x5B626F);
    public static final Color TEKS_REDUP = new Color(0x6B7280);
    public static final Color SUKSES = new Color(0x006400);
    public static final Color BAHAYA = new Color(0xDC2626);

    // ---------- Huruf (poin) ----------
    public static final float HURUF_MEREK = 12f;
    public static final float HURUF_JUDUL_KARTU = 18.25f;
    public static final float HURUF_SUBJUDUL = 10.5f;
    public static final float HURUF_LABEL = 10f;
    public static final float HURUF_ISI = 11f;
    public static final float HURUF_TOMBOL = 11f;
    public static final float HURUF_KECIL = 9f;
    public static final float HURUF_KAKI = 9f;
    public static final float HURUF_MENU = 11f;
    public static final float HURUF_SEKSI = 8f;

    private static final String KELUARGA = pilihKeluarga();

    private Tema() {
        // kelas utilitas — tidak diinstansiasi
    }

    /** Huruf Noto Sans bila tersedia, jika tidak jatuh ke font logis sistem. */
    private static String pilihKeluarga() {
        for (String nama : GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()) {
            if ("Noto Sans".equalsIgnoreCase(nama)) {
                return nama;
            }
        }
        return Font.SANS_SERIF;
    }

    /** Huruf tema; {@code ukuran} dalam poin. */
    public static Font huruf(int gaya, float ukuran) {
        return new Font(KELUARGA, gaya, 12).deriveFont(gaya, ukuran);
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
