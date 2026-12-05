package com.sikasir.stok.ui;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.SwingConstants;

/**
 * Tombol persegi-bulat dengan isi warna, garis tepi opsional, ikon + teks.
 *
 * <p>Digambar sendiri agar radius, warna hover, dan jarak ikon-teks persis mengikuti foto
 * (FlatLaf tidak menyediakan radius khusus per tombol).
 */
public class TombolBulat extends JButton {

    private Color isi;
    private Color isiHover;
    private Color warnaGaris;
    private final int radius;

    public TombolBulat(String teks, Icon ikon, Color isi, Color warnaTeks, Color warnaGaris,
                       int radius, int tinggi, float ukuranHuruf, float tracking) {
        super(teks);
        this.isi = isi;
        this.isiHover = isi == null ? null : isi.darker();
        this.warnaGaris = warnaGaris;
        this.radius = Tema.skala(radius);
        int tinggiScaled = Tema.skala(tinggi);
        setIcon(ikon);
        setForeground(warnaTeks);
        setFont(Tema.hurufBerspasi(Font.BOLD, ukuranHuruf, tracking));
        setIconTextGap(Tema.skala(7));
        setHorizontalAlignment(SwingConstants.CENTER);
        setMargin(new java.awt.Insets(0, 0, 0, 0));
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        FontMetrics fm = getFontMetrics(getFont());
        int lebar = fm.stringWidth(teks == null ? "" : teks) + Tema.skala(26);
        if (ikon != null) {
            lebar += ikon.getIconWidth() + Tema.skala(7);
        }
        setPreferredSize(new Dimension(lebar, tinggiScaled));
        setMinimumSize(new Dimension(lebar, tinggiScaled));
        // BoxLayout memakai maximumSize untuk tinggi; tanpa ini tombol mengecil ke tinggi teks.
        setMaximumSize(new Dimension(lebar, tinggiScaled));
    }

    public TombolBulat(String teks, Icon ikon, Color isi, Color warnaTeks, Color warnaGaris,
                       int radius, int tinggi) {
        this(teks, ikon, isi, warnaTeks, warnaGaris, radius, tinggi, Tema.HURUF_TOMBOL, 0.06f);
    }

    /** Agar bisa dipakai dalam BoxLayout selebar induknya (tombol MASUK). */
    public void selebarInduk() {
        setMaximumSize(new Dimension(Integer.MAX_VALUE, getPreferredSize().height));
        setAlignmentX(LEFT_ALIGNMENT);
    }

    /** Ubah warna isi (dipakai tab segmented saat status aktif berpindah). */
    public void setIsi(Color isiBaru) {
        this.isi = isiBaru;
        this.isiHover = isiBaru == null ? null : isiBaru.darker();
        repaint();
    }

    public void setWarnaGaris(Color garisBaru) {
        this.warnaGaris = garisBaru;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        double l = 0.5;
        double w = getWidth() - 1.0;
        double h = getHeight() - 1.0;
        Color latar = isi;
        if (latar != null) {
            if (!isEnabled()) {
                latar = campur(isi, Color.WHITE, 0.45f);
            } else if (getModel().isRollover() && isiHover != null) {
                latar = isiHover;
            }
            g2.setColor(latar);
            g2.fill(new RoundRectangle2D.Double(l, l, w, h, radius, radius));
        }
        if (warnaGaris != null) {
            g2.setColor(warnaGaris);
            g2.draw(new RoundRectangle2D.Double(l, l, w, h, radius, radius));
        }
        g2.dispose();
        super.paintComponent(g);
    }

    private static Color campur(Color a, Color b, float porsiB) {
        float porsiA = 1f - porsiB;
        return new Color(
                Math.round(a.getRed() * porsiA + b.getRed() * porsiB),
                Math.round(a.getGreen() * porsiA + b.getGreen() * porsiB),
                Math.round(a.getBlue() * porsiA + b.getBlue() * porsiB));
    }
}
