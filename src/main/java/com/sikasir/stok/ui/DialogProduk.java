package com.sikasir.stok.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;
import java.util.concurrent.ExecutionException;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import com.sikasir.stok.KonteksAplikasi;
import com.sikasir.stok.model.Kategori;
import com.sikasir.stok.model.Produk;
import com.sikasir.stok.model.User;

/** Form tambah/ubah produk pada layar Master Data (F4.2). */
public class DialogProduk extends JDialog {

    private final KonteksAplikasi konteks;
    private final User pengguna;
    private final Produk lama;
    private final List<Kategori> kategori;
    private final Runnable setelahSimpan;

    private final KolomTeks nama = KolomTeks.teks();
    private final JComboBox<String> pilihKategori = new JComboBox<>();
    private final KolomTeks harga = KolomTeks.teks();
    private final KolomTeks rasio = KolomTeks.teks();
    private final KolomTeks stokMinimum = KolomTeks.teks();
    private final KolomTeks kedaluwarsa = KolomTeks.teks();
    private final KolomTeks barcode = KolomTeks.teks();
    private final JLabel pesan = Ui.label(" ", false, 8.75f, Tema.BAHAYA);
    private final TombolBulat simpan;

    public DialogProduk(Component induk, KonteksAplikasi konteks, User pengguna, Produk lama,
                        List<Kategori> kategori, Runnable setelahSimpan) {
        super(SwingUtilities.getWindowAncestor(induk),
                lama == null ? "Tambah Produk" : "Ubah Produk", ModalityType.APPLICATION_MODAL);
        this.konteks = konteks;
        this.pengguna = pengguna;
        this.lama = lama;
        this.kategori = kategori;
        this.setelahSimpan = setelahSimpan;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        simpan = new TombolBulat("Simpan", Ikon.CENTANG.ikon(14, Color.WHITE), Tema.AKSEN,
                Color.WHITE, null, 8, 34, 10f, 0f);
        simpan.addActionListener(e -> simpanData());

        setContentPane(buatIsi());
        isiForm();
        pack();
        setMinimumSize(new Dimension(Tema.skala(430), Tema.skala(480)));
        setLocationRelativeTo(induk);
    }

    private JPanel buatIsi() {
        JPanel akar = new JPanel(new BorderLayout());
        akar.setBackground(Tema.PERMUKAAN);
        akar.setBorder(BorderFactory.createEmptyBorder(Tema.skala(18), Tema.skala(20),
                Tema.skala(16), Tema.skala(20)));

        JPanel judul = Ui.transparan(null);
        judul.setLayout(new BoxLayout(judul, BoxLayout.Y_AXIS));
        judul.add(Ui.kicker("Master data · produk", Tema.TEKS_REDUP));
        judul.add(Ui.label(lama == null ? "Tambah Produk Baru" : "Ubah Produk", true, 16f, Tema.TEKS));
        judul.add(Ui.label("Stok hanya berubah lewat Pembelian atau Stock Opname.",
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

        for (Kategori k : kategori) {
            pilihKategori.addItem(k.getNama());
        }
        pilihKategori.setFont(Tema.huruf(Font.PLAIN, 10f));
        pilihKategori.setPreferredSize(new Dimension(Tema.skala(200), Tema.skala(38)));

        tambahBaris(form, gbc, "Nama produk", nama);
        tambahBaris(form, gbc, "Kategori", pilihKategori);
        tambahBaris(form, gbc, "Harga jual per pcs (Rp)", harga);
        tambahBaris(form, gbc, "1 dus = … pcs (konversi)", rasio);
        tambahBaris(form, gbc, "Stok minimum (pcs)", stokMinimum);
        tambahBaris(form, gbc, "Kedaluwarsa (YYYY-MM-DD, opsional)", kedaluwarsa);
        tambahBaris(form, gbc, "Barcode (opsional)", barcode);
        akar.add(form, BorderLayout.CENTER);

        JPanel kaki = Ui.transparan(new BorderLayout());
        kaki.setBorder(BorderFactory.createEmptyBorder(Tema.skala(10), 0, 0, 0));
        JPanel kiri = Ui.transparan(null);
        kiri.setLayout(new BoxLayout(kiri, BoxLayout.Y_AXIS));
        kiri.add(pesan);
        if (lama != null) {
            TombolBulat nonaktif = new TombolBulat("Nonaktifkan produk", null, Tema.MERAH_LEMBUT,
                    Tema.BAHAYA, Tema.MERAH_GARIS, 8, 30, 9f, 0f);
            nonaktif.addActionListener(e -> nonaktifkan());
            kiri.add(Box.createVerticalStrut(Tema.skala(4)));
            kiri.add(nonaktif);
        }
        TombolBulat batal = new TombolBulat("Batal", null, Tema.PERMUKAAN, Tema.TEKS_LEMBUT,
                Tema.GARIS, 8, 34, 10f, 0f);
        batal.addActionListener(e -> dispose());
        JPanel kanan = Ui.baris(batal, Box.createHorizontalStrut(Tema.skala(8)), simpan);
        kaki.add(kiri, BorderLayout.WEST);
        kaki.add(kanan, BorderLayout.EAST);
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
            rasio.isiTeks("1");
            stokMinimum.isiTeks("0");
            return;
        }
        nama.isiTeks(lama.getNama());
        harga.isiTeks(Ui.angkaRupiah(lama.getHargaJual()));
        rasio.isiTeks(lama.getRasioKonversi() == null ? "1" : String.valueOf(lama.getRasioKonversi()));
        stokMinimum.isiTeks(String.valueOf(lama.getStokMinimum()));
        kedaluwarsa.isiTeks(lama.getTanggalExpired() == null ? "" : lama.getTanggalExpired());
        barcode.isiTeks(lama.getBarcode() == null ? "" : lama.getBarcode());
        for (int i = 0; i < kategori.size(); i++) {
            if (kategori.get(i).getId() == lama.getKategoriId()) {
                pilihKategori.setSelectedIndex(i);
                break;
            }
        }
    }

    private void simpanData() {
        pesan.setForeground(Tema.BAHAYA);
        pesan.setText(" ");
        String namaTeks = nama.ambilTeks();
        if (namaTeks == null || namaTeks.isBlank()) {
            pesan.setText("Nama produk wajib diisi.");
            nama.fokuskan();
            return;
        }
        int indeks = pilihKategori.getSelectedIndex();
        if (indeks < 0 || indeks >= kategori.size()) {
            pesan.setText("Pilih kategori produk.");
            return;
        }
        Long hargaSen = Ui.parseRupiah(harga.ambilTeks());
        if (hargaSen == null || hargaSen <= 0) {
            pesan.setText("Harga jual wajib diisi dan lebih dari nol.");
            harga.fokuskan();
            return;
        }
        Integer rasioAngka = angkaPositif(rasio.ambilTeks(), "Rasio konversi");
        if (rasioAngka == null) {
            return;
        }
        Integer minimum = angkaTakNegatif(stokMinimum.ambilTeks(), "Stok minimum");
        if (minimum == null) {
            return;
        }

        Produk p = new Produk();
        p.setId(lama == null ? 0 : lama.getId());
        p.setNama(namaTeks.trim());
        p.setKategoriId(kategori.get(indeks).getId());
        p.setHargaJual(hargaSen);
        p.setRasioKonversi(rasioAngka);
        p.setStokMinimum(minimum);
        String exp = kedaluwarsa.ambilTeks();
        p.setTanggalExpired(exp == null || exp.isBlank() ? null : exp.trim());
        String kode = barcode.ambilTeks();
        p.setBarcode(kode == null || kode.isBlank() ? null : kode.trim());

        simpan.setEnabled(false);
        simpan.setText("MENYIMPAN…");
        new SwingWorker<Produk, Void>() {
            @Override
            protected Produk doInBackground() {
                return lama == null
                        ? konteks.master().tambahProduk(pengguna.getId(), p)
                        : konteks.master().ubahProduk(pengguna.getId(), p);
            }

            @Override
            protected void done() {
                simpan.setEnabled(true);
                simpan.setText("Simpan");
                try {
                    get();
                    setelahSimpan.run();
                    dispose();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    pesan.setForeground(Tema.BAHAYA);
                    pesan.setText(pesan(e.getCause()));
                }
            }
        }.execute();
    }

    private Integer angkaPositif(String teks, String label) {
        Integer angka = angkaTakNegatif(teks, label);
        if (angka == null) {
            return null;
        }
        if (angka <= 0) {
            pesan.setText(label + " harus lebih dari nol.");
            return null;
        }
        return angka;
    }

    private Integer angkaTakNegatif(String teks, String label) {
        String bersih = teks == null ? "" : teks.trim();
        if (bersih.isEmpty()) {
            bersih = "0";
        }
        try {
            int angka = Integer.parseInt(bersih);
            if (angka < 0) {
                pesan.setText(label + " tidak boleh negatif.");
                return null;
            }
            return angka;
        } catch (NumberFormatException e) {
            pesan.setText(label + " harus berupa angka bulat.");
            return null;
        }
    }

    private void nonaktifkan() {
        int pilih = JOptionPane.showConfirmDialog(this,
                "Nonaktifkan produk '" + lama.getNama() + "'?\nProduk tidak akan tampil di POS,"
                        + " tetapi riwayat transaksinya tetap tersimpan.",
                "Nonaktifkan produk", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (pilih != JOptionPane.YES_OPTION) {
            return;
        }
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                konteks.master().setProdukAktif(pengguna.getId(), lama.getId(), false);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    setelahSimpan.run();
                    dispose();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    pesan.setForeground(Tema.BAHAYA);
                    pesan.setText(pesan(e.getCause()));
                }
            }
        }.execute();
    }

    private static String pesan(Throwable t) {
        return t == null || t.getMessage() == null ? "kesalahan tidak diketahui" : t.getMessage();
    }
}
