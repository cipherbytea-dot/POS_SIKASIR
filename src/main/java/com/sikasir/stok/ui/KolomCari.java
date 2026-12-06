package com.sikasir.stok.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** Kolom pencarian berikon di dalam kotak putih membulat. */
public class KolomCari extends JPanel {

    private final JTextField bidang = new JTextField();
    private boolean fokus;

    public KolomCari(String placeholder, Consumer<String> saatBerubah) {
        super(new BorderLayout());
        setOpaque(false);
        bidang.setOpaque(false);
        bidang.setBorder(BorderFactory.createEmptyBorder(0, Tema.skala(8), 0, Tema.skala(10)));
        bidang.setFont(Tema.huruf(Font.PLAIN, 10.5f));
        bidang.setForeground(Tema.TEKS);
        bidang.setCaretColor(Tema.AKSEN);
        bidang.putClientProperty("JTextField.placeholderText", placeholder);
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
        bidang.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                saatBerubah.accept(bidang.getText());
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                saatBerubah.accept(bidang.getText());
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                saatBerubah.accept(bidang.getText());
            }
        });

        JLabel kiri = new JLabel(Ikon.CARI.ikon(15, Tema.TEKS_REDUP));
        kiri.setBorder(BorderFactory.createEmptyBorder(0, Tema.skala(11), 0, 0));
        add(kiri, BorderLayout.WEST);
        add(bidang, BorderLayout.CENTER);
        setPreferredSize(new java.awt.Dimension(Tema.skala(300), Tema.skala(38)));
        setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, Tema.skala(38)));
    }

    public String ambilTeks() {
        return bidang.getText();
    }

    public void fokuskan() {
        bidang.requestFocusInWindow();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        double w = getWidth() - 1.0;
        double h = getHeight() - 1.0;
        g2.setColor(Tema.PERMUKAAN);
        g2.fill(new RoundRectangle2D.Double(0.5, 0.5, w, h, Tema.skala(10), Tema.skala(10)));
        g2.setColor(fokus ? Tema.AKSEN : Tema.GARIS);
        g2.draw(new RoundRectangle2D.Double(0.5, 0.5, w, h, Tema.skala(10), Tema.skala(10)));
        g2.dispose();
    }

    /** Warna latar tidak dipakai; disediakan agar pemanggil tidak mengubah opasitas. */
    public void setLatarTransparan() {
        setOpaque(false);
        repaint();
    }

    /** Warna garis saat tidak fokus (mis. di dalam kartu putih memakai garis lebih terang). */
    public Color garisNormal() {
        return Tema.GARIS;
    }
}
