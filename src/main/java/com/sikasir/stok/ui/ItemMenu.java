package com.sikasir.stok.ui;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.SwingConstants;

/**
 * Satu baris menu sidebar: ikon outline + label, dengan status aktif biru lembut.
 */
public class ItemMenu extends JButton {

    private static final int RADIUS = Tema.skala(9);

    private final Ikon ikon;
    private final String label;
    private final int tinggi;
    private boolean aktif;

    public ItemMenu(String label, Ikon ikon) {
        this(label, ikon, 42, 14, 8);
    }

    /**
     * Item menu dengan geometri mengikuti foto acuan.
     *
     * @param tinggi     tinggi baris menu
     * @param indentasi  jarak ikon dari tepi kiri sidebar
     * @param jarakIkon  jarak ikon ke teks
     */
    public ItemMenu(String label, Ikon ikon, int tinggi, int indentasi, int jarakIkon) {
        super(label);
        this.label = label;
        this.ikon = ikon;
        this.tinggi = Tema.skala(tinggi);
        setHorizontalAlignment(SwingConstants.LEFT);
        setBorder(BorderFactory.createEmptyBorder(0, Tema.skala(indentasi), 0, 0));
        setIconTextGap(Tema.skala(jarakIkon));
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, this.tinggi));
        setPreferredSize(new Dimension(Tema.skala(150), this.tinggi));
        pasangGaya();
    }

    public void setAktif(boolean aktif) {
        this.aktif = aktif;
        pasangGaya();
        repaint();
    }

    public boolean isAktif() {
        return aktif;
    }

    private void pasangGaya() {
        // Foto acuan: label menu aktif berwarna biru dan sedikit lebih tebal (semibold),
        // sedangkan item lain memakai bobot biasa.
        setFont(Tema.huruf(aktif ? Font.BOLD : Font.PLAIN, Tema.HURUF_MENU));
        setForeground(aktif ? Tema.AKSEN : Tema.TEKS);
        setIcon(ikon.ikon(17, aktif ? Tema.AKSEN : Tema.TEKS_LEMBUT));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Color latar = null;
        if (aktif) {
            latar = Tema.AKSEN_LEMBUT;
        } else if (getModel().isRollover()) {
            latar = new Color(0xEFF3F9);
        }
        if (latar != null) {
            g2.setColor(latar);
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), RADIUS, RADIUS));
        }
        g2.dispose();
        super.paintComponent(g);
    }
}
