package com.sikasir.stok.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;

import javax.swing.JButton;

/** Chip pil yang dapat diklik: filter kategori/POS dan filter status Inventaris. */
public class ChipKategori extends JButton {

    private final Color warnaTitik;
    private boolean aktif;
    private int tinggi = 30;
    private int jarakKiri = 13;
    private int jarakTitik = 13;

    public ChipKategori(String teks, Color warnaTitik) {
        super(teks);
        this.warnaTitik = warnaTitik;
        setFont(Tema.huruf(Font.BOLD, 10f));
        setForeground(Tema.TEKS);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 0, 0));
        terapkanUkuran();
    }

    /**
     * Ukuran chip per layar: foto POS memakai pil 26 px, filter Inventaris 32 px.
     * {@code tinggi} dalam satuan kanvas foto; jarak kiri mengatur padding teks/titik.
     */
    public void setUkuran(int tinggiBaru, float ukuranHuruf, int paddingKiri, int lebarTitik) {
        this.tinggi = tinggiBaru;
        this.jarakKiri = paddingKiri;
        this.jarakTitik = lebarTitik;
        setFont(Tema.huruf(Font.BOLD, ukuranHuruf));
        terapkanUkuran();
    }

    private void terapkanUkuran() {
        setPreferredSize(new Dimension(lebar(), Tema.skala(tinggi)));
        setMaximumSize(new Dimension(lebar(), Tema.skala(tinggi)));
    }

    private int lebar() {
        FontMetrics fm = getFontMetrics(getFont());
        int isi = fm.stringWidth(getText()) + Tema.skala(jarakKiri * 2);
        if (warnaTitik != null) {
            isi += Tema.skala(jarakTitik);
        }
        return isi;
    }

    public void setAktif(boolean aktif) {
        this.aktif = aktif;
        setForeground(aktif ? Color.WHITE : Tema.TEKS);
        terapkanUkuran();
        repaint();
    }

    public boolean isAktif() {
        return aktif;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        double w = getWidth() - 1.0;
        double h = getHeight() - 1.0;
        if (aktif) {
            g2.setColor(Tema.AKSEN);
            g2.fill(new RoundRectangle2D.Double(0.5, 0.5, w, h, h, h));
        } else {
            g2.setColor(Tema.PERMUKAAN);
            g2.fill(new RoundRectangle2D.Double(0.5, 0.5, w, h, h, h));
            g2.setColor(Tema.GARIS);
            g2.setStroke(new BasicStroke(1f));
            g2.draw(new RoundRectangle2D.Double(0.5, 0.5, w, h, h, h));
        }

        FontMetrics fm = g2.getFontMetrics(getFont());
        int x = Tema.skala(jarakKiri);
        if (warnaTitik != null) {
            double d = Tema.skala(7);
            g2.setColor(aktif ? Color.WHITE : warnaTitik);
            g2.fill(new Ellipse2D.Double(x, (h - d) / 2.0 + 0.5, d, d));
            x += Tema.skala(jarakTitik);
        }
        g2.setFont(getFont());
        g2.setColor(getForeground());
        int baseline = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
        g2.drawString(getText(), x, baseline);
        g2.dispose();
    }
}
