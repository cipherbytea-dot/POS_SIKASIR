package com.sikasir.stok.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Window;
import java.util.concurrent.ExecutionException;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import com.sikasir.stok.KonteksAplikasi;
import com.sikasir.stok.model.User;
import com.sikasir.stok.service.SesiService;

/**
 * Dialog konfirmasi penutupan sesi (L07/L12). Penutupan WAJIB memakai PIN Kasir dan
 * catatan wajib bila ada selisih; sesi TUTUP langsung beku (PLAN §3.4 butir 4).
 */
public class DialogPINKonfirmasi extends JDialog {

    private final KonteksAplikasi konteks;
    private final User pengguna;
    private final long uangFisik;
    private final Runnable setelahTutup;

    private final KolomTeks pin = KolomTeks.sandi();
    private final KolomTeks catatan = KolomTeks.teks();
    private final JLabel pesan = Ui.label(" ", false, 8.75f, Tema.BAHAYA);
    private final TombolBulat konfirmasi;
    private SesiService.RingkasanRekonsiliasi hasil;

    public DialogPINKonfirmasi(Component induk, KonteksAplikasi konteks, User pengguna,
                               long uangFisik, String catatanAwal, Runnable setelahTutup) {
        super(indukWindow(induk), "Konfirmasi & Tutup Kasir", ModalityType.APPLICATION_MODAL);
        this.konteks = konteks;
        this.pengguna = pengguna;
        this.uangFisik = uangFisik;
        this.setelahTutup = setelahTutup;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        if (catatanAwal != null) {
            catatan.isiTeks(catatanAwal);
        }
        konfirmasi = new TombolBulat("Konfirmasi & Tutup Kasir",
                Ikon.BRANKAS.ikon(14, Color.WHITE), Tema.AKSEN, Color.WHITE, null, 8, 40, 10f, 0f);
        konfirmasi.addActionListener(e -> tutup());
        daftarEsc();

        setContentPane(buatIsi());
        pack();
        setMinimumSize(new Dimension(Tema.skala(392), getPreferredSize().height));
        setResizable(false);
        setLocationRelativeTo(induk);
        pin.fokuskan();
    }

    private JPanel buatIsi() {
        JPanel akar = new JPanel(new BorderLayout());
        akar.setBackground(Tema.PERMUKAAN);
        akar.setBorder(BorderFactory.createEmptyBorder(Tema.skala(18), Tema.skala(20),
                Tema.skala(18), Tema.skala(20)));

        JPanel kepala = Ui.transparan(new BorderLayout(Tema.skala(11), 0));
        kepala.add(tile(), BorderLayout.WEST);
        kepala.add(Ui.label("Konfirmasi & Tutup Kasir", true, 14f, Tema.TEKS), BorderLayout.CENTER);
        akar.add(kepala, BorderLayout.NORTH);

        JPanel form = Ui.transparan(null);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBorder(BorderFactory.createEmptyBorder(Tema.skala(12), 0, 0, 0));
        JLabel info = Ui.label("Uang fisik " + Ui.rupiah(uangFisik)
                + " · sesi TUTUP bersifat beku", false, 8.75f, Tema.TEKS_REDUP);
        info.setAlignmentX(LEFT_ALIGNMENT);
        form.add(info);
        form.add(Box.createVerticalStrut(Tema.skala(12)));
        form.add(label("PIN Kasir"));
        form.add(pin);
        form.add(Box.createVerticalStrut(Tema.skala(10)));
        form.add(label("Catatan selisih (wajib bila ada selisih)"));
        form.add(catatan);
        form.add(Box.createVerticalStrut(Tema.skala(6)));
        pesan.setAlignmentX(LEFT_ALIGNMENT);
        form.add(pesan);
        akar.add(form, BorderLayout.CENTER);

        JPanel kaki = Ui.transparan(new BorderLayout());
        kaki.setBorder(BorderFactory.createEmptyBorder(Tema.skala(14), 0, 0, 0));
        JPanel bungkus = Ui.transparan(new BorderLayout());
        bungkus.setPreferredSize(new Dimension(Tema.skala(352), Tema.skala(40)));
        bungkus.add(konfirmasi, BorderLayout.CENTER);
        kaki.add(bungkus, BorderLayout.CENTER);
        akar.add(kaki, BorderLayout.SOUTH);
        Ui.rataKiri(form);
        return akar;
    }

    private JPanel tile() {
        PanelBulat tile = new PanelBulat(18, Tema.AKSEN_LEMBUT, null);
        tile.setLayout(new BorderLayout());
        tile.setPreferredSize(new Dimension(Tema.skala(36), Tema.skala(36)));
        JLabel gambar = new JLabel(Ikon.BRANKAS.ikon(18, Tema.AKSEN));
        gambar.setHorizontalAlignment(JLabel.CENTER);
        tile.add(gambar, BorderLayout.CENTER);
        return tile;
    }

    private JLabel label(String teks) {
        JLabel l = Ui.label(teks, false, 9.25f, Tema.TEKS_LEMBUT);
        l.setAlignmentX(LEFT_ALIGNMENT);
        l.setBorder(BorderFactory.createEmptyBorder(0, 0, Tema.skala(4), 0));
        return l;
    }

    private void daftarEsc() {
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke("ESCAPE"), javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    private void tutup() {
        String teksPin = pin.ambilTeks();
        if (teksPin == null || teksPin.isBlank()) {
            pesan.setText("PIN Kasir wajib diisi.");
            pin.fokuskan();
            return;
        }
        konfirmasi.setEnabled(false);
        konfirmasi.setText("MENUTUP…");
        new SwingWorker<SesiService.RingkasanRekonsiliasi, Void>() {
            @Override
            protected SesiService.RingkasanRekonsiliasi doInBackground() {
                return konteks.sesi().tutupSesi(pengguna.getId(), teksPin.toCharArray(), uangFisik,
                        catatan.ambilTeks());
            }

            @Override
            protected void done() {
                konfirmasi.setEnabled(true);
                konfirmasi.setText("Konfirmasi & Tutup Kasir");
                try {
                    hasil = get();
                    String selisih = hasil.selisih() == 0 ? "pas"
                            : (hasil.selisih() < 0 ? "kurang " + Ui.rupiah(-hasil.selisih())
                                    : "lebih " + Ui.rupiah(hasil.selisih()));
                    // Induk null: toast harus tetap hidup setelah dialog ini ditutup.
                    Toast.sukses(null,
                            "Sesi " + PanelStruk.nomorSesi(hasil.sesiId()) + " ditutup · Selisih "
                                    + selisih);
                    if (setelahTutup != null) {
                        setelahTutup.run();
                    }
                    dispose();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    pesan.setText(pesan(e.getCause()));
                }
            }
        }.execute();
    }

    /** Hasil rekonsiliasi bila sesi benar-benar tertutup; null bila dibatalkan. */
    public SesiService.RingkasanRekonsiliasi hasil() {
        return hasil;
    }

    private static Window indukWindow(Component induk) {
        if (induk instanceof Window w) {
            return w;
        }
        return induk == null ? null : SwingUtilities.getWindowAncestor(induk);
    }

    private static String pesan(Throwable t) {
        return t == null || t.getMessage() == null ? "kesalahan tidak diketahui" : t.getMessage();
    }
}
