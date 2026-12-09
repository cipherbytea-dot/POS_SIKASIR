package com.sikasir.stok.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.concurrent.ExecutionException;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import com.sikasir.stok.KonteksAplikasi;
import com.sikasir.stok.model.Supplier;
import com.sikasir.stok.model.User;

/** Form tambah/ubah supplier pada layar Master Data (F4.4). */
public class DialogSupplier extends JDialog {

    private final KonteksAplikasi konteks;
    private final User pengguna;
    private final Supplier lama;
    private final Runnable setelahSimpan;

    private final KolomTeks nama = KolomTeks.teks();
    private final KolomTeks kontak = KolomTeks.teks();
    private final KolomTeks alamat = KolomTeks.teks();
    private final KolomTeks catatan = KolomTeks.teks();
    private final JLabel pesan = Ui.label(" ", false, 8.75f, Tema.BAHAYA);
    private final TombolBulat simpan;

    public DialogSupplier(Component induk, KonteksAplikasi konteks, User pengguna, Supplier lama,
                          Runnable setelahSimpan) {
        super(indukWindow(induk),
                lama == null ? "Tambah Supplier" : "Ubah Supplier", ModalityType.APPLICATION_MODAL);
        this.konteks = konteks;
        this.pengguna = pengguna;
        this.lama = lama;
        this.setelahSimpan = setelahSimpan;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        simpan = new TombolBulat("Simpan", Ikon.CENTANG.ikon(14, Color.WHITE), Tema.AKSEN,
                Color.WHITE, null, 8, 34, 10f, 0f);
        simpan.addActionListener(e -> simpanData());

        setContentPane(buatIsi());
        isiForm();
        pack();
        setMinimumSize(new Dimension(Tema.skala(440), Tema.skala(430)));
        setLocationRelativeTo(induk);
    }

    private JPanel buatIsi() {
        JPanel akar = new JPanel(new BorderLayout());
        akar.setBackground(Tema.PERMUKAAN);
        akar.setBorder(BorderFactory.createEmptyBorder(Tema.skala(18), Tema.skala(20),
                Tema.skala(16), Tema.skala(20)));

        JPanel judul = Ui.transparan(null);
        judul.setLayout(new BoxLayout(judul, BoxLayout.Y_AXIS));
        judul.add(Ui.kicker("Master data · supplier", Tema.TEKS_REDUP));
        judul.add(Ui.label(lama == null ? "Tambah Supplier Baru" : "Ubah Supplier",
                true, 16f, Tema.TEKS));
        judul.add(Ui.label("Supplier nonaktif tetap tersimpan untuk riwayat pembelian.",
                false, 8.75f, Tema.TEKS_REDUP));
        akar.add(judul, BorderLayout.NORTH);

        JPanel form = Ui.transparan(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(Tema.skala(14), 0, 0, 0));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(0, 0, Tema.skala(8), 0);

        tambahBaris(form, gbc, "Nama supplier", nama);
        tambahBaris(form, gbc, "Kontak telepon (opsional)", kontak);
        tambahBaris(form, gbc, "Alamat (opsional)", alamat);
        tambahBaris(form, gbc, "Catatan (opsional)", catatan);
        akar.add(form, BorderLayout.CENTER);

        JPanel kaki = Ui.transparan(new BorderLayout());
        kaki.setBorder(BorderFactory.createEmptyBorder(Tema.skala(10), 0, 0, 0));
        kaki.add(pesan, BorderLayout.WEST);
        TombolBulat batal = new TombolBulat("Batal", null, Tema.PERMUKAAN, Tema.TEKS_LEMBUT,
                Tema.GARIS, 8, 34, 10f, 0f);
        batal.addActionListener(e -> dispose());
        kaki.add(Ui.baris(batal, Box.createHorizontalStrut(Tema.skala(8)), simpan),
                BorderLayout.EAST);
        akar.add(kaki, BorderLayout.SOUTH);
        return akar;
    }

    private void tambahBaris(JPanel form, GridBagConstraints gbc, String label, Component isian) {
        JLabel l = Ui.label(label, false, 9.25f, Tema.TEKS_LEMBUT);
        l.setBorder(BorderFactory.createEmptyBorder(0, 0, Tema.skala(3), 0));
        form.add(l, gbc);
        gbc.gridy++;
        form.add(isian, gbc);
        gbc.gridy++;
    }

    private void isiForm() {
        if (lama == null) {
            return;
        }
        nama.isiTeks(lama.getNama());
        kontak.isiTeks(lama.getKontakTelepon() == null ? "" : lama.getKontakTelepon());
        alamat.isiTeks(lama.getAlamat() == null ? "" : lama.getAlamat());
        catatan.isiTeks(lama.getCatatan() == null ? "" : lama.getCatatan());
    }

    private void simpanData() {
        pesan.setText(" ");
        String namaTeks = nama.ambilTeks();
        if (namaTeks == null || namaTeks.isBlank()) {
            pesan.setText("Nama supplier wajib diisi.");
            nama.fokuskan();
            return;
        }

        Supplier s = new Supplier();
        s.setId(lama == null ? 0 : lama.getId());
        s.setNama(namaTeks.trim());
        s.setKontakTelepon(teksAtauNull(kontak.ambilTeks()));
        s.setAlamat(teksAtauNull(alamat.ambilTeks()));
        s.setCatatan(teksAtauNull(catatan.ambilTeks()));

        simpan.setEnabled(false);
        simpan.setText("MENYIMPAN…");
        new SwingWorker<Supplier, Void>() {
            @Override
            protected Supplier doInBackground() {
                return lama == null
                        ? konteks.master().tambahSupplier(pengguna.getId(), s)
                        : konteks.master().ubahSupplier(pengguna.getId(), s);
            }

            @Override
            protected void done() {
                simpan.setEnabled(true);
                simpan.setText("Simpan");
                try {
                    Supplier hasil = get();
                    Toast.sukses(null, "Supplier " + hasil.getNama()
                            + (lama == null ? " ditambahkan." : " diperbarui."));
                    if (setelahSimpan != null) {
                        setelahSimpan.run();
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

    private static java.awt.Window indukWindow(Component induk) {
        if (induk instanceof java.awt.Window w) {
            return w;
        }
        return induk == null ? null : SwingUtilities.getWindowAncestor(induk);
    }

    private static String teksAtauNull(String teks) {
        return teks == null || teks.isBlank() ? null : teks.trim();
    }

    private static String pesan(Throwable t) {
        return t == null || t.getMessage() == null ? "kesalahan tidak diketahui" : t.getMessage();
    }
}
