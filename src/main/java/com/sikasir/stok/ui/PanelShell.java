package com.sikasir.stok.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Font;

import javax.swing.BorderFactory;
import javax.swing.JPanel;

import com.sikasir.stok.model.SesiKasir;
import com.sikasir.stok.model.User;

/**
 * Kerangka aplikasi setelah login: bar atas, sidebar per peran, dan area layar (CardLayout).
 *
 * <p>Layar isi dibangun pada F4.2 (kasir) dan F4.3 (pemilik); pada F4.1 area layar berisi
 * placeholder netral agar navigasi sidebar dapat diuji.
 */
public class PanelShell extends JPanel {

    private final CardLayout kartu = new CardLayout();
    private final JPanel isi = new JPanel(kartu);
    private final BarAtas barAtas;

    public PanelShell(User pengguna, SesiKasir sesi, Runnable aksiKeluar) {
        setLayout(new BorderLayout());
        setBackground(Tema.LATAR);

        barAtas = new BarAtas(pengguna, sesi, aksiKeluar);
        add(barAtas, BorderLayout.NORTH);

        boolean pemilik = "PEMILIK".equals(pengguna.getRole());
        String rilis = pemilik ? "F4.3" : "F4.2";
        String[] layar = pemilik
                ? new String[] {"Dashboard", "Laporan", "Pengaturan"}
                : new String[] {"Dashboard", "POS Kasir", "Master Data", "Pembelian", "Stock Opname", "Tutup Kasir"};

        isi.setOpaque(true);
        isi.setBackground(Tema.LATAR);
        for (String nama : layar) {
            JPanel bungkus = new JPanel(new BorderLayout());
            bungkus.setOpaque(false);
            bungkus.setBorder(BorderFactory.createEmptyBorder(Tema.skala(20), Tema.skala(20), Tema.skala(20), Tema.skala(20)));
            bungkus.add(new PanelPlaceholder(nama, "Layar ini dibangun pada " + rilis + "."),
                    BorderLayout.CENTER);
            isi.add(bungkus, nama);
        }

        BarSamping samping = new BarSamping(pengguna, nama -> kartu.show(isi, nama));
        JPanel tengah = new JPanel(new BorderLayout());
        tengah.setOpaque(false);
        tengah.add(samping, BorderLayout.WEST);
        tengah.add(isi, BorderLayout.CENTER);
        add(tengah, BorderLayout.CENTER);
        kartu.show(isi, "Dashboard");
    }

    /** Hentikan jam berjalan saat pengguna keluar. */
    public void hentikan() {
        barAtas.hentikan();
    }
}
