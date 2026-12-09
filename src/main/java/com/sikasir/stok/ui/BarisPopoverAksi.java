package com.sikasir.stok.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;

/**
 * Popover aksi baris (L12): kartu putih berisi daftar aksi berikon, dipakai untuk baris
 * transaksi maupun baris produk tanpa menambah kolom yang tidak ada di foto acuan.
 */
public class BarisPopoverAksi extends JPopupMenu {

    private final JPanel daftar = new JPanel();

    public BarisPopoverAksi() {
        setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        setOpaque(false);
        PanelBulat kartu = new PanelBulat(9, Tema.PERMUKAAN, Tema.GARIS_KARTU);
        kartu.setLayout(new BorderLayout());
        kartu.setBorder(BorderFactory.createEmptyBorder(Tema.skala(4), 0, Tema.skala(4), 0));

        daftar.setOpaque(false);
        daftar.setLayout(new BoxLayout(daftar, BoxLayout.Y_AXIS));
        kartu.add(daftar, BorderLayout.CENTER);
        add(kartu);
        setPreferredSize(new Dimension(Tema.skala(216), Tema.skala(10)));
    }

    /** Tambah satu aksi; {@code warna} menentukan warna ikon & teks (mis. merah untuk void). */
    public BarisPopoverAksi tambah(String label, Ikon ikon, Color warna, Runnable aksi) {
        if (daftar.getComponentCount() > 0) {
            JPanel garis = Ui.transparan(new BorderLayout());
            JPanel isi = Ui.transparan(new BorderLayout());
            isi.setBackground(Tema.GARIS_TABEL);
            isi.setOpaque(true);
            isi.setPreferredSize(new Dimension(0, Math.max(1, Tema.skala(1))));
            garis.add(isi, BorderLayout.CENTER);
            daftar.add(garis);
        }

        JPanel baris = Ui.transparan(new BorderLayout());
        baris.setBorder(BorderFactory.createEmptyBorder(Tema.skala(9), Tema.skala(12),
                Tema.skala(9), Tema.skala(12)));
        Color warnaIkon = warna == null ? Tema.AKSEN : warna;
        JLabel teks = Ui.label(label, false, 9.75f, warna == null ? Tema.TEKS : warna);
        if (ikon != null) {
            teks.setIcon(ikon.ikon(14, warnaIkon));
            teks.setIconTextGap(Tema.skala(9));
        }
        baris.add(teks, BorderLayout.CENTER);
        baris.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        baris.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                baris.setOpaque(true);
                baris.setBackground(Tema.PERMUKAAN_LEMBUT);
                baris.repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                baris.setOpaque(false);
                baris.repaint();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                setVisible(false);
                aksi.run();
            }
        });
        daftar.add(baris);
        return this;
    }

    /** Tampilkan tepat di bawah pemicu (tombol tiga titik / sel baris). */
    public void tampil(Component pemicu) {
        show(pemicu, pemicu.getWidth() - getPreferredSize().width, pemicu.getHeight() + Tema.skala(2));
    }

    /** Ukuran konten untuk harness tangkapan layar. */
    public JPanel konten() {
        return (JPanel) getComponent(0);
    }
}
