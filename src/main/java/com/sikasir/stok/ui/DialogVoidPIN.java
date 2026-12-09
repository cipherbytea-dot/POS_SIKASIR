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
import com.sikasir.stok.model.Penjualan;
import com.sikasir.stok.model.User;

/**
 * Dialog void transaksi (L12) — hanya PEMILIK dengan PIN Pemilik + alasan wajib.
 * Void tidak menghapus data: status menjadi VOID dan stok dikembalikan (PLAN §3.4).
 */
public class DialogVoidPIN extends JDialog {

    private final KonteksAplikasi konteks;
    private final User pengguna;
    private final Penjualan penjualan;

    private final KolomTeks alasan = KolomTeks.teks();
    private final KolomTeks pin = KolomTeks.sandi();
    private final JLabel pesan = Ui.label(" ", false, 8.75f, Tema.BAHAYA);
    private final TombolBulat konfirmasi;
    private boolean berhasil;

    public DialogVoidPIN(Component induk, KonteksAplikasi konteks, User pengguna,
                         Penjualan penjualan) {
        super(indukWindow(induk), "Void " + Ui.nomorTrx(penjualan.getId()),
                ModalityType.APPLICATION_MODAL);
        this.konteks = konteks;
        this.pengguna = pengguna;
        this.penjualan = penjualan;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        konfirmasi = new TombolBulat("Konfirmasi Void & Kembalikan Stok",
                Ikon.HAPUS.ikon(14, Color.WHITE), Tema.BAHAYA, Color.WHITE, null, 8, 40, 9.75f, 0f);
        konfirmasi.addActionListener(e -> simpan());
        boolean pemilik = pengguna != null && "PEMILIK".equals(pengguna.getRole());
        konfirmasi.setEnabled(pemilik);
        if (!pemilik) {
            pesan.setText("Void hanya bisa dilakukan oleh PEMILIK.");
        }
        daftarEsc();

        setContentPane(buatIsi());
        pack();
        setMinimumSize(new Dimension(Tema.skala(366), getPreferredSize().height));
        setResizable(false);
        setLocationRelativeTo(induk);
        alasan.fokuskan();
    }

    private JPanel buatIsi() {
        JPanel akar = new JPanel(new BorderLayout());
        akar.setBackground(Tema.PERMUKAAN);
        akar.setBorder(BorderFactory.createEmptyBorder(Tema.skala(18), Tema.skala(20),
                Tema.skala(18), Tema.skala(20)));

        JPanel kepala = Ui.transparan(new BorderLayout(Tema.skala(11), 0));
        kepala.add(tile(), BorderLayout.WEST);
        kepala.add(Ui.label("Void " + Ui.nomorTrx(penjualan.getId()), true, 14f, Tema.BAHAYA),
                BorderLayout.CENTER);
        akar.add(kepala, BorderLayout.NORTH);

        JPanel form = Ui.transparan(null);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBorder(BorderFactory.createEmptyBorder(Tema.skala(12), 0, 0, 0));
        JLabel info = Ui.label("Stok dikembalikan dan transaksi ditandai VOID — data tidak dihapus.",
                false, 8.75f, Tema.TEKS_REDUP);
        info.setAlignmentX(LEFT_ALIGNMENT);
        form.add(info);
        form.add(Box.createVerticalStrut(Tema.skala(12)));
        form.add(label("Alasan void (wajib)"));
        form.add(alasan);
        form.add(Box.createVerticalStrut(Tema.skala(10)));
        form.add(label("PIN Pemilik"));
        form.add(pin);
        form.add(Box.createVerticalStrut(Tema.skala(6)));
        pesan.setAlignmentX(LEFT_ALIGNMENT);
        form.add(pesan);
        akar.add(form, BorderLayout.CENTER);

        JPanel kaki = Ui.transparan(new BorderLayout());
        kaki.setBorder(BorderFactory.createEmptyBorder(Tema.skala(14), 0, 0, 0));
        JPanel bungkus = Ui.transparan(new BorderLayout());
        bungkus.setPreferredSize(new Dimension(Tema.skala(326), Tema.skala(40)));
        bungkus.add(konfirmasi, BorderLayout.CENTER);
        kaki.add(bungkus, BorderLayout.CENTER);
        akar.add(kaki, BorderLayout.SOUTH);
        Ui.rataKiri(form);
        return akar;
    }

    private JPanel tile() {
        PanelBulat tile = new PanelBulat(18, Tema.MERAH_LEMBUT, Tema.MERAH_GARIS);
        tile.setLayout(new BorderLayout());
        tile.setPreferredSize(new Dimension(Tema.skala(36), Tema.skala(36)));
        JLabel gambar = new JLabel(Ikon.PERINGATAN.ikon(18, Tema.BAHAYA));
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

    private void simpan() {
        String teksAlasan = alasan.ambilTeks();
        if (teksAlasan == null || teksAlasan.isBlank()) {
            pesan.setText("Alasan void wajib diisi.");
            alasan.fokuskan();
            return;
        }
        String teksPin = pin.ambilTeks();
        if (teksPin == null || teksPin.isBlank()) {
            pesan.setText("PIN Pemilik wajib diisi.");
            pin.fokuskan();
            return;
        }
        konfirmasi.setEnabled(false);
        konfirmasi.setText("MEMPROSES…");
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                konteks.sesi().voidPenjualan(penjualan.getId(), pengguna.getId(),
                        teksPin.toCharArray(), teksAlasan.trim());
                return null;
            }

            @Override
            protected void done() {
                konfirmasi.setEnabled(true);
                konfirmasi.setText("Konfirmasi Void & Kembalikan Stok");
                try {
                    get();
                    berhasil = true;
                    // Induk null: toast harus tetap hidup setelah dialog ini ditutup.
                    Toast.peringatan(null, "Transaksi " + Ui.nomorTrx(penjualan.getId())
                            + " di-void · stok dikembalikan");
                    dispose();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    pesan.setText(pesan(e.getCause()));
                }
            }
        }.execute();
    }

    /** True bila void berhasil disimpan (dipakai DialogStruk untuk memuat ulang status). */
    public boolean berhasil() {
        return berhasil;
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
