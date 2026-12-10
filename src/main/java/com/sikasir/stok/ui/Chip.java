package com.sikasir.stok.ui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

import javax.swing.JComponent;

/**
 * Chip pil (ikon + teks) untuk penanda peran dan status sesi pada bar atas.
 */
public class Chip extends JComponent {

    private String teks;
    private final Ikon ikon;
    private final Color isi;
    private final Color warnaTeks;
    private final Color warnaGaris;
    private final Color warnaIkon;
    private final Font huruf;
    private final int tinggi;
    private final int padding;
    private final int jarakIkon;
    /** Ukuran ikon dalam satuan kanvas foto; penskalaan dilakukan sekali oleh {@link Ikon#ikon}. */
    private final int ukuranIkonFoto;

    public Chip(String teks, Ikon ikon, Color isi, Color warnaTeks, Color warnaGaris,
                Color warnaIkon, int tinggi, float ukuranHuruf) {
        this(teks, ikon, isi, warnaTeks, warnaGaris, warnaIkon, tinggi, ukuranHuruf, 12, 5);
    }

    /** Padding/jarak ikon dapat diatur karena chip peran dan chip sesi pada foto berbeda kerapatan. */
    public Chip(String teks, Ikon ikon, Color isi, Color warnaTeks, Color warnaGaris,
                Color warnaIkon, int tinggi, float ukuranHuruf, int padding, int jarakIkon) {
        this(teks, ikon, isi, warnaTeks, warnaGaris, warnaIkon, tinggi, ukuranHuruf, padding,
                jarakIkon, Math.round(tinggi * 0.52f));
    }

    /**
     * Ukuran ikon eksplisit; dipakai chip status yang ikon lingkarnya harus lebih besar dari
     * ikon pil biasa agar sebanding dengan teks pada foto acuan.
     */
    public Chip(String teks, Ikon ikon, Color isi, Color warnaTeks, Color warnaGaris,
                Color warnaIkon, int tinggi, float ukuranHuruf, int padding, int jarakIkon,
                int ukuranIkon) {
        this.teks = teks;
        this.ikon = ikon;
        this.isi = isi;
        this.warnaTeks = warnaTeks;
        this.warnaGaris = warnaGaris;
        this.warnaIkon = warnaIkon;
        this.tinggi = Tema.skala(tinggi);
        this.padding = Tema.skala(padding);
        this.jarakIkon = Tema.skala(jarakIkon);
        this.ukuranIkonFoto = ukuranIkon;
        this.huruf = Tema.huruf(Font.BOLD, ukuranHuruf);
        setFont(huruf);
        setOpaque(false);
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(huruf);
        int lebar = fm.stringWidth(teks) + padding * 2;
        if (ikon != null) {
            lebar += Tema.skala(ukuranIkonFoto) + jarakIkon;
        }
        return new Dimension(lebar, tinggi);
    }

    @Override
    public Dimension getMaximumSize() {
        return getPreferredSize();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        double w = getWidth() - 1.0;
        double h = getHeight() - 1.0;
        double r = h;
        if (isi != null) {
            g2.setColor(isi);
            g2.fill(new RoundRectangle2D.Double(0.5, 0.5, w, h, r, r));
        }
        if (warnaGaris != null) {
            g2.setColor(warnaGaris);
            g2.draw(new RoundRectangle2D.Double(0.5, 0.5, w, h, r, r));
        }
        FontMetrics fm = g2.getFontMetrics(huruf);
        int ukuranIkon = Tema.skala(ukuranIkonFoto);
        int x = padding;
        if (ikon != null) {
            ikon.ikon(ukuranIkonFoto, warnaIkon).paintIcon(this, g2, x, (getHeight() - ukuranIkon) / 2);
            x += ukuranIkon + jarakIkon;
        }
        g2.setFont(huruf);
        g2.setColor(warnaTeks);
        int baseline = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
        g2.drawString(teks, x, baseline);
        g2.dispose();
    }

    public void setTeks(String teksBaru) {
        this.teks = teksBaru;
        revalidate();
        repaint();
    }

    public String getTeks() {
        return teks;
    }
}
