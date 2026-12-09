package com.sikasir.stok.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Point;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JWindow;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * Notifikasi toast ringkas (ikon + teks) sesuai foto L12.
 *
 * <p>Setiap toast selalu memakai ikon dan teks — status tidak pernah dibedakan warna saja
 * (PLAN §3.5). Toast menutup sendiri setelah beberapa detik atau lewat tombol silang.
 */
public final class Toast {

    /** Jenis pesan menentukan ikon dan warna, bukan satu-satunya penanda status. */
    public enum Jenis {
        SUKSES, PERINGATAN, GALAT
    }

    private Toast() {
        // kelas utilitas
    }

    public static void sukses(Component induk, String pesan) {
        tampilkan(induk, pesan, Jenis.SUKSES);
    }

    public static void peringatan(Component induk, String pesan) {
        tampilkan(induk, pesan, Jenis.PERINGATAN);
    }

    public static void galat(Component induk, String pesan) {
        tampilkan(induk, pesan, Jenis.GALAT);
    }

    public static void tampilkan(Component induk, String pesan, Jenis jenis) {
        if (pesan == null || pesan.isBlank()) {
            return;
        }
        Color isi;
        Color garis;
        Color warna;
        Ikon ikon;
        switch (jenis) {
            case SUKSES -> {
                isi = Tema.HIJAU_LEMBUT;
                garis = Tema.HIJAU_GARIS;
                warna = Tema.SUKSES_TERANG;
                ikon = Ikon.CENTANG;
            }
            case PERINGATAN -> {
                isi = Tema.KUNING_LEMBUT;
                garis = Tema.KUNING_GARIS;
                warna = Tema.KUNING;
                ikon = Ikon.PERINGATAN;
            }
            default -> {
                isi = Tema.MERAH_LEMBUT;
                garis = Tema.MERAH_GARIS;
                warna = Tema.BAHAYA;
                ikon = Ikon.SERU;
            }
        }

        Window indukJendela = induk == null ? null : SwingUtilities.getWindowAncestor(induk);
        JWindow jendela = indukJendela == null ? new JWindow() : new JWindow(indukJendela);
        jendela.setAlwaysOnTop(true);

        PanelBulat panel = new PanelBulat(10, isi, garis);
        panel.setLayout(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(Tema.skala(10), Tema.skala(14),
                Tema.skala(10), Tema.skala(12)));

        JLabel lambang = new JLabel(ikon.ikon(15, warna));
        lambang.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, Tema.skala(9)));
        JLabel teks = Ui.label(pesan, false, 9.5f, Tema.TEKS);
        JLabel tutup = Ui.label("✕", true, 9f, warna);
        tutup.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        tutup.setBorder(BorderFactory.createEmptyBorder(0, Tema.skala(12), 0, Tema.skala(2)));

        JPanel isiPanel = Ui.transparan(null);
        isiPanel.setLayout(new BoxLayout(isiPanel, BoxLayout.X_AXIS));
        isiPanel.add(lambang);
        isiPanel.add(teks);
        isiPanel.add(Box.createHorizontalGlue());
        isiPanel.add(tutup);
        panel.add(isiPanel, BorderLayout.CENTER);

        jendela.setContentPane(panel);
        panel.setPreferredSize(new Dimension(Tema.skala(430),
                Math.max(Tema.skala(38), panel.getPreferredSize().height)));

        Timer timer = new Timer(5000, e -> jendela.dispose());
        timer.setRepeats(false);
        tutup.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                timer.stop();
                jendela.dispose();
            }
        });

        jendela.pack();
        Point titik = titikPojok(indukJendela, jendela.getSize());
        jendela.setLocation(titik);
        jendela.setVisible(true);
        timer.start();
    }

    private static Point titikPojok(Window induk, Dimension ukuran) {
        if (induk == null || !induk.isShowing()) {
            java.awt.GraphicsEnvironment lingkungan =
                    java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment();
            java.awt.Rectangle batas = lingkungan.getMaximumWindowBounds();
            return new Point(batas.x + batas.width - ukuran.width - Tema.skala(24),
                    batas.y + batas.height - ukuran.height - Tema.skala(24));
        }
        java.awt.Rectangle batas = induk.getBounds();
        return new Point(batas.x + batas.width - ukuran.width - Tema.skala(24),
                batas.y + batas.height - ukuran.height - Tema.skala(24));
    }

    /** Label ikon teks kecil dipakai dialog lain untuk pesan penolakan. */
    static JLabel labelIkon(Ikon ikon, Color warna, String pesan, Color warnaTeks) {
        JLabel label = Ui.label(pesan, false, 9.5f, warnaTeks);
        label.setIcon(ikon.ikon(14, warna));
        label.setIconTextGap(Tema.skala(7));
        label.setFont(Tema.huruf(Font.PLAIN, 9.5f));
        return label;
    }
}
