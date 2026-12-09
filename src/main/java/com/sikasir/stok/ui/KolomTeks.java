package com.sikasir.stok.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.geom.RoundRectangle2D;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.text.JTextComponent;

/**
 * Kolom isian persegi-bulat: kotak putih bergaris tipis, berubah warna garis saat fokus.
 *
 * <p>Dua varian: teks biasa dan sandi/PIN (dengan tombol mata untuk menampilkan isi).
 * Tinggi dan radius mengikuti kartu login pada foto acuan.
 */
public class KolomTeks extends JPanel {

    private static final int TINGGI = Tema.skala(44);
    private static final int RADIUS = Tema.skala(10);

    private final JTextComponent bidang;
    private final JButton tombolMata;
    private boolean fokus;

    private KolomTeks(boolean sandi) {
        super(new BorderLayout());
        setOpaque(false);
        if (sandi) {
            JPasswordField sandiBidang = new JPasswordField();
            bidang = sandiBidang;
        } else {
            bidang = new JTextField();
        }
        bidang.setOpaque(false);
        bidang.setFont(Tema.huruf(Font.PLAIN, Tema.HURUF_ISI));
        bidang.setForeground(Tema.TEKS);
        bidang.setCaretColor(Tema.AKSEN);
        bidang.setBorder(BorderFactory.createEmptyBorder(0, Tema.skala(13), 0, Tema.skala(10)));
        bidang.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                fokus = true;
                repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                fokus = false;
                repaint();
            }
        });
        add(bidang, BorderLayout.CENTER);

        if (sandi) {
            tombolMata = new JButton(Ikon.MATA.ikon(17, Tema.TEKS_REDUP));
            tombolMata.setContentAreaFilled(false);
            tombolMata.setBorderPainted(false);
            tombolMata.setFocusPainted(false);
            tombolMata.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            tombolMata.setMargin(new Insets(0, 0, 0, 0));
            tombolMata.setToolTipText("Tampilkan/sembunyikan isian");
            tombolMata.addActionListener(e -> tukarTampilanSandi());
            JPanel bungkus = new JPanel(new BorderLayout());
            bungkus.setOpaque(false);
            bungkus.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, Tema.skala(13)));
            bungkus.add(tombolMata, BorderLayout.CENTER);
            add(bungkus, BorderLayout.EAST);
        } else {
            tombolMata = null;
        }
    }

    public static KolomTeks teks() {
        return new KolomTeks(false);
    }

    public static KolomTeks sandi() {
        return new KolomTeks(true);
    }

    public String ambilTeks() {
        if (bidang instanceof JPasswordField sandi) {
            return new String(sandi.getPassword());
        }
        return ((JTextField) bidang).getText();
    }

    public void isiTeks(String teks) {
        if (bidang instanceof JPasswordField sandi) {
            sandi.setText(teks);
        } else {
            ((JTextField) bidang).setText(teks);
        }
    }

    public void kosongkan() {
        isiTeks("");
    }

    public void fokuskan() {
        bidang.requestFocusInWindow();
    }

    /** Isi kolom rata kanan — dipakai nominal uang seperti Modal Awal Laci (foto L12). */
    public KolomTeks rataKanan() {
        if (bidang instanceof JTextField teks) {
            teks.setHorizontalAlignment(JTextField.RIGHT);
        }
        return this;
    }

    /** Komponen isian di dalam (untuk pemasangan aksi Enter). */
    public JComponent komponen() {
        return bidang;
    }

    private void tukarTampilanSandi() {
        JPasswordField sandi = (JPasswordField) bidang;
        boolean tersembunyi = sandi.getEchoChar() != 0;
        sandi.setEchoChar(tersembunyi ? (char) 0 : '\u2022');
        tombolMata.setIcon((tersembunyi ? Ikon.MATA_TUTUP : Ikon.MATA).ikon(17, Tema.TEKS_REDUP));
        repaint();
    }

    @Override
    public java.awt.Dimension getPreferredSize() {
        return new java.awt.Dimension(Tema.skala(200), TINGGI);
    }

    @Override
    public java.awt.Dimension getMaximumSize() {
        return new java.awt.Dimension(Integer.MAX_VALUE, TINGGI);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        double w = getWidth() - 1.0;
        double h = getHeight() - 1.0;
        g2.setColor(Tema.PERMUKAAN);
        g2.fill(new RoundRectangle2D.Double(0.5, 0.5, w, h, RADIUS, RADIUS));
        g2.setColor(fokus ? Tema.AKSEN : Tema.GARIS);
        g2.draw(new RoundRectangle2D.Double(0.5, 0.5, w, h, RADIUS, RADIUS));
        g2.dispose();
    }
}
