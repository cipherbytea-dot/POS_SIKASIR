package com.sikasir.stok.ui;

import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.concurrent.ExecutionException;
import java.util.logging.Logger;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingWorker;

import com.sikasir.stok.KonteksAplikasi;
import com.sikasir.stok.model.SesiKasir;
import com.sikasir.stok.model.User;

/**
 * Jendela utama aplikasi: satu CardLayout berisi kartu login dan shell per peran.
 *
 * <p>Login sukses → muat sesi AKTIF (di worker) → tampilkan shell sesuai peran.
 * Tombol Keluar kembali ke kartu login tanpa menutup sesi kas harian.
 */
public class JendelaUtama extends JFrame {

    private static final Logger LOG = Logger.getLogger(JendelaUtama.class.getName());

    private final KonteksAplikasi konteks;
    private final CardLayout kartu = new CardLayout();
    private final JPanel akar = new JPanel(kartu);
    private PanelShell shell;

    public JendelaUtama(KonteksAplikasi konteks, String usernameAwal) {
        super("SIKASIR-STOK");
        this.konteks = konteks;
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                // Batas minimum dipasang SETELAH jendela tampil: bila dipasang sebelum tampil,
                // window manager memberi area konten dua kali lipat dari ukuran jendela.
                pasangUkuranMinimal();
            }

            @Override
            public void windowClosing(WindowEvent e) {
                tutupAplikasi();
            }
        });
        akar.setBackground(Tema.LATAR_MASUK);
        akar.setOpaque(true);
        setContentPane(akar);
        tampilkanMasuk(usernameAwal);
        setLocationRelativeTo(null);
        setExtendedState(getExtendedState() | MAXIMIZED_BOTH);
    }

    /**
     * Ukuran minimum PLAN §3.5 adalah 1280×800 satuan acuan (ikut skala global). Nilai ini
     * dibatasi area kerja layar supaya jendela tidak pernah melebihi layar, dan tinggi
     * dikurangi dekorasi jendela karena batas minimum Swing berlaku pada area konten.
     */
    private void pasangUkuranMinimal() {
        Rectangle kerja = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        Insets dekorasi = getInsets();
        int lebar = Math.min(Tema.skala(1280), kerja.width);
        int tinggi = Math.min(Tema.skala(800), kerja.height - dekorasi.top - dekorasi.bottom);
        setMinimumSize(new Dimension(lebar, Math.max(1, tinggi)));
    }

    private void tampilkanMasuk(String usernameAwal) {
        akar.removeAll();
        akar.add(new PanelMasuk(konteks, this::setelahMasuk, usernameAwal), "masuk");
        kartu.show(akar, "masuk");
        akar.revalidate();
        akar.repaint();
    }

    private void setelahMasuk(User pengguna) {
        new SwingWorker<SesiKasir, Void>() {
            @Override
            protected SesiKasir doInBackground() {
                return konteks.sesi().sesiAktif();
            }

            @Override
            protected void done() {
                SesiKasir sesi;
                try {
                    sesi = get();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    sesi = null;
                } catch (ExecutionException e) {
                    LOG.warning("Gagal membaca sesi AKTIF: " + e.getCause());
                    sesi = null;
                }
                tampilkanShell(pengguna, sesi);
            }
        }.execute();
    }

    private void tampilkanShell(User pengguna, SesiKasir sesi) {
        if (shell != null) {
            shell.hentikan();
        }
        shell = new PanelShell(konteks, pengguna, sesi, this::keluar);
        akar.removeAll();
        akar.add(shell, "shell");
        kartu.show(akar, "shell");
        akar.revalidate();
        akar.repaint();
    }

    /** Keluar ke kartu login; sesi kas harian sengaja TIDAK ditutup (itu wewenang Tutup Kasir). */
    public void keluar() {
        if (shell != null) {
            shell.hentikan();
            shell = null;
        }
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() {
                return konteks.preferensi().ambilUsername();
            }

            @Override
            protected void done() {
                String username;
                try {
                    username = get();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    username = "";
                } catch (ExecutionException e) {
                    LOG.warning("Gagal membaca preferensi: " + e.getCause());
                    username = "";
                }
                tampilkanMasuk(username);
            }
        }.execute();
    }

    private void tutupAplikasi() {
        if (shell != null) {
            shell.hentikan();
        }
        konteks.tutup();
        dispose();
        System.exit(0);
    }
}
