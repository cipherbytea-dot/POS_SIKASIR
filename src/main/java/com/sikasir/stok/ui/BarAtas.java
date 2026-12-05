package com.sikasir.stok.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;

import com.sikasir.stok.model.SesiKasir;
import com.sikasir.stok.model.User;

/**
 * Bar atas aplikasi: lambang, merek, chip peran; jam nyata, chip sesi AKTIF, dan tombol Keluar.
 */
public class BarAtas extends JPanel {

    private static final DateTimeFormatter FORMAT_JAM = DateTimeFormatter.ofPattern("HH:mm");

    private final JLabel labelJam = new JLabel();
    private final Timer pewaktu;

    public BarAtas(User pengguna, SesiKasir sesi, Runnable aksiKeluar) {
        setOpaque(false);
        setLayout(new BorderLayout());
        setPreferredSize(new java.awt.Dimension(0, Tema.skala(56)));

        labelJam.setFont(Tema.huruf(Font.PLAIN, 10f));
        labelJam.setForeground(Tema.TEKS_LEMBUT);
        labelJam.setText(LocalTime.now().format(FORMAT_JAM));

        add(buatKiri(pengguna), BorderLayout.WEST);
        add(buatKanan(sesi, aksiKeluar), BorderLayout.EAST);

        // Jam pada foto adalah waktu nyata, bukan angka statis.
        pewaktu = new Timer(1000, e -> labelJam.setText(LocalTime.now().format(FORMAT_JAM)));
        pewaktu.start();
    }

    /** Hentikan pewaktu saat pengguna keluar agar tidak ada timer berjalan di latar. */
    public void hentikan() {
        pewaktu.stop();
    }

    private JPanel buatKiri(User pengguna) {
        JPanel kiri = new JPanel();
        kiri.setOpaque(false);
        kiri.setLayout(new BoxLayout(kiri, BoxLayout.X_AXIS));
        kiri.setBorder(BorderFactory.createEmptyBorder(Tema.skala(8), Tema.skala(23), 0, 0));

        PanelBulat lambang = new PanelBulat(9, Tema.AKSEN, null);
        lambang.setLayout(new BorderLayout());
        lambang.setPreferredSize(new java.awt.Dimension(Tema.skala(29), Tema.skala(29)));
        lambang.setMinimumSize(new java.awt.Dimension(Tema.skala(29), Tema.skala(29)));
        lambang.setMaximumSize(new java.awt.Dimension(Tema.skala(29), Tema.skala(29)));
        JLabel isiLambang = new JLabel(Ikon.LOGO.ikon(16, Color.WHITE, 1.9f));
        isiLambang.setHorizontalAlignment(JLabel.CENTER);
        lambang.add(isiLambang, BorderLayout.CENTER);

        JLabel merek = new JLabel("SIKASIR-STOK");
        merek.setFont(Tema.huruf(Font.BOLD, Tema.HURUF_MEREK));
        merek.setForeground(Tema.TEKS);

        boolean pemilik = "PEMILIK".equals(pengguna.getRole());
        // Foto: chip peran owner biru lembut tanpa garis; chip kasir latar hampir putih dengan garis tipis.
        Chip peran = pemilik
                ? new Chip("Owner (Pemilik)", Ikon.PERISAI_CENTANG,
                        Tema.AKSEN_LEMBUT, Tema.AKSEN, null, Tema.AKSEN, 19, 9f, 7, 3)
                : new Chip("Kasir", Ikon.PENGGUNA,
                        Tema.PERMUKAAN_LEMBUT, Tema.TEKS, Tema.GARIS_KARTU, Tema.AKSEN, 19, 9f, 7, 3);

        kiri.add(lambang);
        kiri.add(Box.createHorizontalStrut(Tema.skala(6)));
        kiri.add(merek);
        kiri.add(Box.createHorizontalStrut(Tema.skala(10)));
        kiri.add(peran);
        return kiri;
    }

    private JPanel buatKanan(SesiKasir sesi, Runnable aksiKeluar) {
        JPanel kanan = new JPanel();
        kanan.setOpaque(false);
        kanan.setLayout(new BoxLayout(kanan, BoxLayout.X_AXIS));
        kanan.setBorder(BorderFactory.createEmptyBorder(Tema.skala(7), 0, 0, Tema.skala(21)));

        kanan.add(new JLabel(Ikon.JAM.ikon(16, Tema.TEKS_LEMBUT)));
        kanan.add(Box.createHorizontalStrut(Tema.skala(2)));
        kanan.add(labelJam);
        kanan.add(Box.createHorizontalStrut(Tema.skala(12)));

        if (sesi != null) {
            Chip chipSesi = new Chip("Sesi #" + sesi.getId(), Ikon.KASIR,
                    Tema.AKSEN_LEMBUT_TERANG, Tema.TEKS, null, Tema.AKSEN, 22, 9.5f, 15, 8);
            kanan.add(chipSesi);
            kanan.add(Box.createHorizontalStrut(Tema.skala(17)));
        }

        TombolBulat keluar = new TombolBulat("Keluar", Ikon.KELUAR.ikon(15, Tema.TEKS),
                Tema.PERMUKAAN, Tema.TEKS, Tema.GARIS_KARTU, 9, 31, 10f, 0f);
        keluar.addActionListener(e -> aksiKeluar.run());
        kanan.add(keluar);
        kanan.setAlignmentY(CENTER_ALIGNMENT);
        return kanan;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(Tema.PERMUKAAN);
        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.setColor(Tema.GARIS_TERANG);
        g2.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
        g2.dispose();
    }
}
