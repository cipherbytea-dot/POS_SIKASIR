package com.sikasir.stok.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

import javax.swing.JPanel;

import com.sikasir.stok.model.Penjualan;
import com.sikasir.stok.model.PenjualanDetail;
import com.sikasir.stok.service.PenjualanService;

/**
 * Kartu struk 58 mm untuk pratinjau L11 — digambar {@code Graphics2D} agar hasil layar
 * identik dengan kertas struk (tanpa library printer thermal).
 *
 * <p>Ukuran &amp; jarak mengikuti foto {@code ui-referensi/Struk.png} (kanvas 318×457):
 * kepala toko, meta nota, daftar item, ringkasan, pesan kaki, dan barcode Code 39.
 */
public class PanelStruk extends JPanel {

    private static final Color TINTA = new Color(0x181D26);
    private static final Color TINTA_REDUP = new Color(0x4B5563);
    private static final Color KERTAS = new Color(0xFFFFFF);
    private static final Color GARIS_PUTUS = new Color(0xDFE1E8);
    private static final DateTimeFormatter WAKTU_STRUK =
            DateTimeFormatter.ofPattern("dd/MM/yy HH:mm");

    private static final int LEBAR = 318;
    private static final int KIRI = 49;
    private static final int KANAN = 269;
    private static final int TINGGI_ITEM = 29;

    private PenjualanService.StrukPenjualan data;

    public PanelStruk(PenjualanService.StrukPenjualan data) {
        setOpaque(false);
        this.data = data;
        perbaruiUkuran();
    }

    public void setData(PenjualanService.StrukPenjualan data) {
        this.data = data;
        perbaruiUkuran();
        revalidate();
        repaint();
    }

    public PenjualanService.StrukPenjualan getData() {
        return data;
    }

    private void perbaruiUkuran() {
        Dimension ukuran = new Dimension(Tema.skala(LEBAR), Tema.skala(tinggiKartu()));
        setPreferredSize(ukuran);
        setMinimumSize(ukuran);
        setMaximumSize(ukuran);
    }

    private int jumlahItem() {
        return data == null ? 0 : data.detail().size();
    }

    /** Tinggi kartu dihitung dari jumlah item agar struk banyak baris tetap utuh. */
    private int tinggiKartu() {
        return garisKaki() + 123;
    }

    /** Posisi garis putus terakhir; 145 + n×29 + (1 + 39 + 62). */
    private int garisKaki() {
        return 145 + jumlahItem() * TINGGI_ITEM + 102;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        int lebar = getWidth();
        int tinggi = getHeight();
        g2.setColor(KERTAS);
        g2.fill(new RoundRectangle2D.Double(0, 0, lebar - 1, tinggi - 1,
                s(10), s(10)));
        g2.setColor(new Color(0xF0F1F2));
        g2.setStroke(new BasicStroke((float) s(1)));
        g2.draw(new RoundRectangle2D.Double(0.5, 0.5, lebar - 2, tinggi - 2,
                s(10), s(10)));

        if (data == null) {
            tengah(g2, "Memuat struk…", s(35), Tema.huruf(Font.PLAIN, 9f), TINTA_REDUP);
            g2.dispose();
            return;
        }

        Penjualan penjualan = data.penjualan();
        Font judul = Tema.hurufBerspasi(Font.BOLD, 9f, 0.12f);
        Font alamat = Tema.huruf(Font.PLAIN, 9.75f);
        Font meta = Tema.huruf(Font.PLAIN, 8.5f);
        Font namaItem = Tema.hurufBerspasi(Font.BOLD, 8.5f, 0.04f);
        Font qty = Tema.huruf(Font.PLAIN, 9.25f);
        Font totalItem = Tema.huruf(Font.PLAIN, 9f);
        Font totalBesar = Tema.huruf(Font.BOLD, 9.75f);
        Font kaki = Tema.huruf(Font.PLAIN, 9.75f);

        int kiri = (int) s(KIRI);
        int kanan = (int) s(KANAN);

        tengah(g2, "KANTIN MASJID", s(35), judul, TINTA);
        tengah(g2, "BAITURRAHMAN", s(50), judul, TINTA);
        tengah(g2, "Jl. Raya Kadugede", s(67), alamat, TINTA_REDUP);
        tengah(g2, "Kab. Kuningan", s(80), alamat, TINTA_REDUP);
        putus(g2, s(97), kiri, kanan);

        teks(g2, "No", kiri, s(105), meta, TINTA_REDUP);
        teks(g2, ": " + Ui.nomorTrx(penjualan.getId()),
                kiri + lebar(g2, "No", meta) + s(3), s(105), meta, TINTA);
        kananTeks(g2, waktuStruk(penjualan.getWaktu()), kanan, s(105), meta, TINTA);
        teks(g2, "Kasir", kiri, s(119), meta, TINTA_REDUP);
        teks(g2, ": " + aman(data.kasir()),
                kiri + lebar(g2, "Kasir", meta) + s(1), s(119), meta, TINTA);
        kananTeks(g2, "Sesi  " + nomorSesi(penjualan.getSesiId()), kanan, s(119), meta, TINTA);
        putus(g2, s(136), kiri, kanan);

        int y = 145;
        long subtotal = 0;
        int totalPcs = 0;
        for (PenjualanDetail d : data.detail()) {
            teks(g2, d.getNamaProdukSnapshot().toUpperCase(java.util.Locale.forLanguageTag("id-ID")),
                    kiri, s(y), namaItem, TINTA);
            teks(g2, d.getQtyPcs() + " x " + Ui.angkaRupiah(d.getHargaJualSatuan()),
                    kiri + s(7), s(y + 13), qty, TINTA);
            kananTeks(g2, Ui.angkaRupiah(d.getSubtotal()), kanan, s(y + 13), qty, TINTA);
            subtotal += d.getSubtotal();
            totalPcs += d.getQtyPcs();
            y += TINGGI_ITEM;
        }

        int garisTiga = y + 1;
        putus(g2, s(garisTiga), kiri, kanan);
        teks(g2, "Total Item", kiri, s(garisTiga + 9), totalItem, TINTA_REDUP);
        kananTeks(g2, totalPcs + " pcs", kanan, s(garisTiga + 9), totalItem, TINTA);
        teks(g2, "Subtotal", kiri, s(garisTiga + 25), totalItem, TINTA_REDUP);
        kananTeks(g2, Ui.rupiah(subtotal), kanan, s(garisTiga + 25), totalItem, TINTA);

        int garisEmpat = garisTiga + 39;
        putus(g2, s(garisEmpat), kiri, kanan);
        teks(g2, "TOTAL", kiri, s(garisEmpat + 8), totalBesar, TINTA);
        kananTeks(g2, Ui.rupiah(penjualan.getTotal()), kanan, s(garisEmpat + 8),
                totalBesar, TINTA);
        teks(g2, "TUNAI", kiri, s(garisEmpat + 28), totalItem, TINTA_REDUP);
        kananTeks(g2, Ui.rupiah(penjualan.getBayarTunai()), kanan, s(garisEmpat + 28),
                totalItem, TINTA);
        teks(g2, "KEMBALI", kiri, s(garisEmpat + 45), totalItem, TINTA_REDUP);
        kananTeks(g2, Ui.rupiah(penjualan.getKembalian()), kanan, s(garisEmpat + 45),
                totalItem, TINTA);

        int garisLima = garisEmpat + 62;
        putus(g2, s(garisLima), kiri, kanan);
        tengah(g2, "Barang yang sudah dibeli", s(garisLima + 9), kaki, TINTA_REDUP);
        tengah(g2, "tidak dapat ditukar/dikembalikan.", s(garisLima + 23), kaki, TINTA_REDUP);
        tengah(g2, "Terima kasih atas kunjungan Anda", s(garisLima + 40), kaki, TINTA_REDUP);

        barcode(g2, "*" + Ui.nomorTrx(penjualan.getId()).replace("#", "") + "*",
                (getWidth() - s(123)) / 2.0, s(garisLima + 55), s(123), s(19));
        tengah(g2, "*TRX-" + String.format("%04d", penjualan.getId()) + "*",
                s(garisLima + 80), Tema.hurufBerspasi(Font.PLAIN, 7.5f, 0.14f), TINTA_REDUP);

        g2.dispose();
    }

    private double lebar(Graphics2D g2, String teks, Font font) {
        g2.setFont(font);
        return g2.getFontMetrics().stringWidth(teks);
    }

    private void teks(Graphics2D g2, String teks, double x, double atas, Font font, Color warna) {
        g2.setFont(font);
        g2.setColor(warna);
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(teks, (float) x, (float) (atas - s(3) + fm.getAscent()));
    }

    private void kananTeks(Graphics2D g2, String teks, double kanan, double atas, Font font,
                           Color warna) {
        g2.setFont(font);
        g2.setColor(warna);
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(teks, (float) (kanan - fm.stringWidth(teks)),
                (float) (atas - s(3) + fm.getAscent()));
    }

    private void tengah(Graphics2D g2, String teks, double atas, Font font, Color warna) {
        g2.setFont(font);
        g2.setColor(warna);
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(teks, (float) ((getWidth() - fm.stringWidth(teks)) / 2.0),
                (float) (atas - s(3) + fm.getAscent()));
    }

    private void putus(Graphics2D g2, double y, double kiri, double kanan) {
        g2.setColor(GARIS_PUTUS);
        g2.setStroke(new BasicStroke((float) Math.max(1, s(1)), BasicStroke.CAP_BUTT,
                BasicStroke.JOIN_MITER, 10f, new float[] {(float) Math.max(1, s(3)),
                    (float) Math.max(1, s(2))}, 0f));
        g2.draw(new java.awt.geom.Line2D.Double(kiri, y, kanan, y));
    }

    /**
     * Barcode Code 39 asli untuk nomor transaksi (bukan gambar hiasan): pola sembilan
     * elemen per karakter dengan rasio lebar 1:2, plus satu modul jarak antarkarakter.
     */
    private void barcode(Graphics2D g2, String isi, double kiri, double atas, double lebar,
                         double tinggi) {
        String[] pola = new String[128];
        pola['0'] = "000110100";
        pola['1'] = "100100001";
        pola['2'] = "001100001";
        pola['3'] = "101100000";
        pola['4'] = "000110001";
        pola['5'] = "100110000";
        pola['6'] = "001110000";
        pola['7'] = "000100101";
        pola['8'] = "100100100";
        pola['9'] = "001100100";
        pola['A'] = "100001001";
        pola['B'] = "001001001";
        pola['C'] = "101001000";
        pola['D'] = "000011001";
        pola['E'] = "100011000";
        pola['F'] = "001011000";
        pola['G'] = "000001101";
        pola['H'] = "100001100";
        pola['I'] = "001001100";
        pola['J'] = "000011100";
        pola['K'] = "100000011";
        pola['L'] = "001000011";
        pola['M'] = "101000010";
        pola['N'] = "000010011";
        pola['O'] = "100010010";
        pola['P'] = "001010010";
        pola['Q'] = "000000111";
        pola['R'] = "100000110";
        pola['S'] = "001000110";
        pola['T'] = "000010110";
        pola['U'] = "110000001";
        pola['V'] = "011000001";
        pola['W'] = "111000000";
        pola['X'] = "010010001";
        pola['Y'] = "110010000";
        pola['Z'] = "011010000";
        pola['-'] = "010000101";
        pola['.'] = "110000100";
        pola[' '] = "011000100";
        pola['$'] = "010101000";
        pola['/'] = "010100010";
        pola['+'] = "010001010";
        pola['%'] = "000101010";
        pola['*'] = "010010100";

        double modul = lebar / (isi.length() * 13.0);
        g2.setColor(TINTA);
        double x = kiri;
        for (int c = 0; c < isi.length(); c++) {
            char ch = Character.toUpperCase(isi.charAt(c));
            String kode = ch < 128 ? pola[ch] : null;
            if (kode == null) {
                continue;
            }
            for (int i = 0; i < kode.length(); i++) {
                double lebarElemen = (kode.charAt(i) == '1' ? 2.0 : 1.0) * modul;
                if (i % 2 == 0) {
                    g2.fill(new java.awt.geom.Rectangle2D.Double(x, atas, lebarElemen, tinggi));
                }
                x += lebarElemen;
            }
            x += modul;
        }
    }

    private static String waktuStruk(String iso) {
        if (iso == null) {
            return "—";
        }
        try {
            return LocalDateTime.parse(iso.replace(' ', 'T')).format(WAKTU_STRUK);
        } catch (DateTimeParseException e) {
            return iso;
        }
    }

    /** Nomor sesi zero-pad dua digit seperti foto ("Sesi #08"). */
    static String nomorSesi(long id) {
        return String.format("#%02d", id);
    }

    private static String aman(String teks) {
        return teks == null || teks.isBlank() ? "—" : teks;
    }

    private static double s(double px) {
        return px * Tema.SKALA;
    }
}
