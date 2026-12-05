package com.sikasir.stok.ui;

import java.awt.Font;
import java.awt.GridBagLayout;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
 * Placeholder netral untuk layar yang dibangun pada milestone berikutnya (F4.2/F4.3).
 *
 * <p>Hanya kerangka sementara agar navigasi sidebar dapat diuji sejak F4.1; tidak pernah
 * menjadi bagian tampilan akhir.
 */
public class PanelPlaceholder extends JPanel {

    public PanelPlaceholder(String judul, String keterangan) {
        setOpaque(false);
        setLayout(new GridBagLayout());

        PanelBulat kartu = new PanelBulat(16, Tema.PERMUKAAN, Tema.GARIS_KARTU);
        kartu.setLayout(new BoxLayout(kartu, BoxLayout.Y_AXIS));
        kartu.setBorder(BorderFactory.createEmptyBorder(Tema.skala(30), Tema.skala(40), Tema.skala(30), Tema.skala(40)));

        JLabel labelJudul = new JLabel(judul);
        labelJudul.setFont(Tema.huruf(Font.BOLD, 16f));
        labelJudul.setForeground(Tema.TEKS);
        labelJudul.setAlignmentX(CENTER_ALIGNMENT);
        JLabel labelKeterangan = new JLabel(keterangan);
        labelKeterangan.setFont(Tema.huruf(Font.PLAIN, 10f));
        labelKeterangan.setForeground(Tema.TEKS_REDUP);
        labelKeterangan.setHorizontalAlignment(SwingConstants.CENTER);
        labelKeterangan.setAlignmentX(CENTER_ALIGNMENT);

        kartu.add(labelJudul);
        kartu.add(Box.createVerticalStrut(Tema.skala(8)));
        kartu.add(labelKeterangan);
        add(kartu);
    }
}
