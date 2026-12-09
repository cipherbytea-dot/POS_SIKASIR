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
import com.sikasir.stok.model.SesiKasir;
import com.sikasir.stok.model.User;

/**
 * Dialog "Buka Sesi Kas Baru" (L12). Modal awal default diisi dari uang fisik sesi
 * TUTUP terakhir dan boleh diubah (PLAN §3.4 butir 4).
 */
public class DialogBukaSesi extends JDialog {

    private final KonteksAplikasi konteks;
    private final User pengguna;
    private final Runnable setelahBuka;

    private final KolomTeks modal = KolomTeks.teks().rataKanan();
    private final JLabel pesan = Ui.label(" ", false, 8.75f, Tema.BAHAYA);
    private final JLabel keterangan = Ui.label(" ", false, 8.75f, Tema.TEKS_REDUP);
    private final TombolBulat mulai;

    public DialogBukaSesi(Component induk, KonteksAplikasi konteks, User pengguna,
                          Runnable setelahBuka) {
        super(indukWindow(induk), "Buka Sesi Kas Baru", ModalityType.APPLICATION_MODAL);
        this.konteks = konteks;
        this.pengguna = pengguna;
        this.setelahBuka = setelahBuka;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        mulai = new TombolBulat("Mulai Sesi", null, Tema.AKSEN, Color.WHITE, null, 8, 40, 10f, 0f);
        mulai.addActionListener(e -> buka());
        daftarEsc();

        setContentPane(buatIsi());
        pack();
        setMinimumSize(new Dimension(Tema.skala(344), getPreferredSize().height));
        setResizable(false);
        setLocationRelativeTo(induk);
        muatSaran();
    }

    private JPanel buatIsi() {
        JPanel akar = new JPanel(new BorderLayout());
        akar.setBackground(Tema.PERMUKAAN);
        akar.setBorder(BorderFactory.createEmptyBorder(Tema.skala(18), Tema.skala(20),
                Tema.skala(18), Tema.skala(20)));

        JPanel kepala = Ui.transparan(new BorderLayout(Tema.skala(11), 0));
        kepala.add(tile(Ikon.BRANKAS, Tema.AKSEN_LEMBUT, Tema.AKSEN), BorderLayout.WEST);
        kepala.add(Ui.label("Buka Sesi Kas Baru", true, 13.5f, Tema.TEKS), BorderLayout.CENTER);
        akar.add(kepala, BorderLayout.NORTH);

        JPanel form = Ui.transparan(null);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBorder(BorderFactory.createEmptyBorder(Tema.skala(14), 0, 0, 0));
        keterangan.setAlignmentX(LEFT_ALIGNMENT);
        form.add(keterangan);
        form.add(Box.createVerticalStrut(Tema.skala(12)));
        JLabel label = Ui.label("Modal Awal Laci (Rp)", false, 9.25f, Tema.TEKS_LEMBUT);
        label.setAlignmentX(LEFT_ALIGNMENT);
        form.add(label);
        form.add(Box.createVerticalStrut(Tema.skala(5)));
        form.add(modal);
        form.add(Box.createVerticalStrut(Tema.skala(6)));
        pesan.setAlignmentX(LEFT_ALIGNMENT);
        form.add(pesan);
        akar.add(form, BorderLayout.CENTER);

        JPanel kaki = Ui.transparan(new BorderLayout());
        kaki.setBorder(BorderFactory.createEmptyBorder(Tema.skala(14), 0, 0, 0));
        JPanel bungkus = Ui.transparan(new BorderLayout());
        bungkus.setPreferredSize(new Dimension(Tema.skala(304), Tema.skala(40)));
        bungkus.add(mulai, BorderLayout.CENTER);
        kaki.add(bungkus, BorderLayout.CENTER);
        akar.add(kaki, BorderLayout.SOUTH);
        Ui.rataKiri(form);
        return akar;
    }

    private JPanel tile(Ikon ikon, Color isi, Color warna) {
        PanelBulat tile = new PanelBulat(9, isi, null);
        tile.setLayout(new BorderLayout());
        tile.setPreferredSize(new Dimension(Tema.skala(34), Tema.skala(34)));
        JLabel gambar = new JLabel(ikon.ikon(18, warna));
        gambar.setHorizontalAlignment(JLabel.CENTER);
        tile.add(gambar, BorderLayout.CENTER);
        return tile;
    }

    private void daftarEsc() {
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke("ESCAPE"), javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    private void muatSaran() {
        new SwingWorker<long[], Void>() {
            @Override
            protected long[] doInBackground() {
                return new long[] {konteks.sesi().nomorBerikutnya(),
                    konteks.sesi().modalAwalDisarankan()};
            }

            @Override
            protected void done() {
                try {
                    long[] hasil = get();
                    mulai.setText("Mulai Sesi " + PanelStruk.nomorSesi(hasil[0]));
                    modal.isiTeks(Ui.angkaRupiah(hasil[1]));
                    keterangan.setText("Default diisi dari uang fisik sesi "
                            + PanelStruk.nomorSesi(hasil[0] - 1) + " sebelumnya (boleh diubah).");
                    modal.fokuskan();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    pesan.setText(pesan(e.getCause()));
                }
            }
        }.execute();
    }

    private void buka() {
        Long modalSen = Ui.parseRupiah(modal.ambilTeks());
        if (modalSen == null || modalSen < 0) {
            pesan.setText("Modal awal harus berupa angka dan tidak negatif.");
            modal.fokuskan();
            return;
        }
        mulai.setEnabled(false);
        mulai.setText("MEMBUKA…");
        new SwingWorker<SesiKasir, Void>() {
            @Override
            protected SesiKasir doInBackground() {
                return konteks.sesi().bukaSesi(pengguna.getId(), modalSen);
            }

            @Override
            protected void done() {
                mulai.setEnabled(true);
                try {
                    SesiKasir sesi = get();
                    // Induk null: toast harus tetap hidup setelah dialog ini ditutup.
                    Toast.sukses(null, "Sesi " + PanelStruk.nomorSesi(sesi.getId())
                            + " dibuka · Modal awal " + Ui.rupiah(sesi.getModalAwal()));
                    if (setelahBuka != null) {
                        setelahBuka.run();
                    }
                    dispose();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    mulai.setText("Mulai Sesi");
                    pesan.setText(pesan(e.getCause()));
                }
            }
        }.execute();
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
