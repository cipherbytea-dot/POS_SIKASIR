package com.sikasir.stok.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Kartu ringkasan angka (KPI) untuk Dashboard &amp; Inventaris; label atas, nilai besar, keterangan. */
public class KartuKPI extends PanelBulat {

    private final JLabel nilai;
    private final JLabel keterangan;
    private final Color warnaNilai;

    public KartuKPI(String judul, Ikon ikon, Color warnaIkon, Color isi, Color garis, Color warnaNilai) {
        super(14, isi, garis);
        this.warnaNilai = warnaNilai;
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(Tema.skala(22), Tema.skala(19), Tema.skala(13), Tema.skala(15)));

        JPanel atas = Ui.transparan(null);
        atas.setLayout(new BoxLayout(atas, BoxLayout.X_AXIS));
        JLabel label = Ui.label(judul, false, 10.25f, Tema.TEKS_LEMBUT);
        atas.add(label);
        atas.add(Box.createHorizontalGlue());
        if (ikon != null) {
            JLabel lambang = new JLabel(ikon.ikon(16, warnaIkon));
            atas.add(lambang);
        }

        nilai = Ui.label("—", true, 19.25f, warnaNilai);
        nilai.setBorder(BorderFactory.createEmptyBorder(Tema.skala(5), 0, 0, 0));
        keterangan = Ui.label(" ", false, 9.25f, Tema.TEKS_REDUP);
        keterangan.setBorder(BorderFactory.createEmptyBorder(Tema.skala(4), 0, 0, 0));

        JPanel bawah = Ui.transparan(null);
        bawah.setLayout(new BoxLayout(bawah, BoxLayout.Y_AXIS));
        bawah.add(nilai);
        bawah.add(keterangan);

        add(atas, BorderLayout.NORTH);
        add(bawah, BorderLayout.CENTER);
    }

    public void setNilai(String teksNilai, String teksKeterangan) {
        nilai.setText(teksNilai);
        keterangan.setText(teksKeterangan == null || teksKeterangan.isBlank() ? " " : teksKeterangan);
    }

    public void setNilai(String teksNilai, String teksKeterangan, Color warna) {
        nilai.setForeground(warna);
        setNilai(teksNilai, teksKeterangan);
        keterangan.setForeground(Tema.TEKS_REDUP);
        keterangan.setIcon(null);
    }

    /**
     * Keterangan berwarna + ikon kecil (mis. tren naik hijau pada KPI Omzet foto L08).
     * Status tetap dibawa teks, bukan warna semata.
     */
    public void setKeterangan(String teks, Color warna, Ikon ikon) {
        keterangan.setText(teks == null || teks.isBlank() ? " " : teks);
        keterangan.setForeground(warna);
        if (ikon == null) {
            keterangan.setIcon(null);
        } else {
            keterangan.setIcon(ikon.ikon(11, warna));
            keterangan.setIconTextGap(Tema.skala(4));
        }
    }

    public Color getWarnaNilai() {
        return warnaNilai;
    }

    /** Ikon titik kategori kecil (dipakai chip kategori dan tabel). */
    public static javax.swing.Icon titik(Color warna, int px) {
        int ukuran = Tema.skala(px);
        return new javax.swing.Icon() {
            @Override
            public void paintIcon(java.awt.Component c, java.awt.Graphics g, int x, int y) {
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                        java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(warna);
                g2.fillOval(x, y, ukuran, ukuran);
                g2.dispose();
            }

            @Override
            public int getIconWidth() {
                return ukuran;
            }

            @Override
            public int getIconHeight() {
                return ukuran;
            }
        };
    }

    /** Geser blok isi dari tepi atas (foto Inventaris memakai jarak 2 px lebih rapat). */
    public void aturJarakAtas(int px) {
        setBorder(BorderFactory.createEmptyBorder(Tema.skala(px), Tema.skala(19),
                Tema.skala(13), Tema.skala(15)));
    }

    /** Geser keterangan kecil terhadap nilai (jarak foto per layar). */
    public void aturJarakKeterangan(int px) {
        keterangan.setBorder(BorderFactory.createEmptyBorder(Tema.skala(px), 0, 0, 0));
    }

    /** Font nilai saat layar butuh ukuran berbeda (mis. KPI besar di Inventaris). */
    public void setUkuranNilai(float ukuran) {
        nilai.setFont(Tema.huruf(Font.BOLD, ukuran));
    }
}
