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
    private final Color isi;
    private final Color garis;
    private boolean bayangan;

    public PanelBulat(int radius, Color isi, Color garis) {
        this.radius = radius;
        this.isi = isi;
        this.garis = garis;
        setOpaque(false);
    }

    public void setBayangan(boolean bayangan) {
        this.bayangan = bayangan;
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
                g2.fill(new RoundRectangle2D.Double(l, l + i, w, h, radius, radius));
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
}
