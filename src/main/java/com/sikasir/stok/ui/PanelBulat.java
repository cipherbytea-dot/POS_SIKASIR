package com.sikasir.stok.ui;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

import javax.swing.JPanel;

/**
 * Panel persegi-bulat dengan isi dan garis tepi opsional.
 *
 * <p>Dipakai untuk kartu login, chip, dan wadah lain; bayangan sangat halus agar
 * tampilannya setara foto acuan tanpa mengganggu latar grid.
 */
public class PanelBulat extends JPanel {

    private final int radius;
    private Color isi;
    private Color garis;
    private boolean bayangan;
    private boolean potongIsi;

    public PanelBulat(int radius, Color isi, Color garis) {
        this.radius = Tema.skala(radius);
        this.isi = isi;
        this.garis = garis;
        setOpaque(false);
    }

    public void setBayangan(boolean bayangan) {
        this.bayangan = bayangan;
    }

    /** Ubah warna isi (dipakai banner status yang berganti merah/kuning/hijau). */
    public void setIsi(Color isiBaru) {
        this.isi = isiBaru;
        repaint();
    }

    /** Ubah warna garis tepi. */
    public void setGaris(Color garisBaru) {
        this.garis = garisBaru;
        repaint();
    }

    /**
     * Potong seluruh komponen anak mengikuti sudut kartu.
     *
     * <p>Dipakai kartu login: strip kaki berwarna abu-abu harus ikut membulat di sudut bawah,
     * bukan menimpa garis tepi kartu (bug tampilan F4.1 sebelumnya).
     */
    public void setPotongIsi(boolean potongIsi) {
        this.potongIsi = potongIsi;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        double l = 0.5;
        double w = getWidth() - 1.0;
        double h = getHeight() - 1.0;
        if (bayangan) {
            for (int i = 3; i >= 1; i--) {
                g2.setColor(new Color(30, 34, 42, 4 + i));
                g2.fill(new RoundRectangle2D.Double(l, l + Tema.skala(i), w, h, radius, radius));
            }
        }
        if (isi != null) {
            g2.setColor(isi);
            g2.fill(new RoundRectangle2D.Double(l, l, w, h, radius, radius));
        }
        if (garis != null) {
            g2.setColor(garis);
            g2.draw(new RoundRectangle2D.Double(l, l, w, h, radius, radius));
        }
        g2.dispose();
        super.paintComponent(g);
    }

    @Override
    protected void paintChildren(Graphics g) {
        if (!potongIsi) {
            super.paintChildren(g);
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.clip(new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 1.0, getHeight() - 1.0,
                radius, radius));
        super.paintChildren(g2);
        g2.dispose();
        // Garis tepi digambar ulang di atas anak agar strip kaki tidak menutupinya.
        if (garis != null) {
            Graphics2D g3 = (Graphics2D) g.create();
            g3.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g3.setColor(garis);
            g3.draw(new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 1.0, getHeight() - 1.0,
                    radius, radius));
            g3.dispose();
        }
    }
}
