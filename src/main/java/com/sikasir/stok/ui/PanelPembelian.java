package com.sikasir.stok.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import com.sikasir.stok.KonteksAplikasi;
import com.sikasir.stok.model.Produk;
import com.sikasir.stok.model.Supplier;
import com.sikasir.stok.model.User;
import com.sikasir.stok.service.PembelianService;
import com.sikasir.stok.util.TanggalWaktu;
import static com.sikasir.stok.ui.Ui.bidangBulat;
import static com.sikasir.stok.ui.Ui.bidangPilihan;

/** L05 Pembelian / Stok Masuk: nota grosir per dus, subtotal, lalu simpan dengan HPP moving average. */
public class PanelPembelian extends JPanel implements Layar {

    private static final DateTimeFormatter TANGGAL_TAMPIL = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final KonteksAplikasi konteks;
    private final User pengguna;

    private final JComboBox<String> pilihSupplier = new JComboBox<>();
    private final JTextField tanggal = new JTextField();
    private final JTextField nomorNota = new JTextField();
    private final JComboBox<String> metodeBayar = new JComboBox<>(new String[] {"Tunai", "Transfer", "Kredit"});
    private final JComboBox<String> pilihProduk = new JComboBox<>();
    private final JPanel panelBaris = Ui.transparan(null);
    private final JLabel infoKaki = Ui.label("0 SKU · 0 unit pcs", true, 9.5f, Tema.TEKS);
    private final JLabel totalKaki = Ui.label("Rp 0", true, 17f, Tema.TEKS);
    private final JLabel pesan = Ui.label(" ", false, 8.75f, Tema.TEKS_REDUP);
    private final TombolBulat tombolSimpan;

    private final List<Baris> baris = new ArrayList<>();
    private List<Supplier> supplier = List.of();
    private List<Produk> produk = List.of();
    private boolean sedangMemuat;

    public PanelPembelian(KonteksAplikasi konteks, User pengguna) {
        this.konteks = konteks;
        this.pengguna = pengguna;
        setOpaque(false);
        setLayout(new BorderLayout());

        tombolSimpan = new TombolBulat("SIMPAN PEMBELIAN", Ikon.TRUK.ikon(15, Color.WHITE),
                Tema.AKSEN, Color.WHITE, null, 8, 34, 10f, 0.04f);
        tombolSimpan.addActionListener(e -> simpan());

        add(buatIsi(), BorderLayout.CENTER);
        isiTanggal();
    }

    private void isiTanggal() {
        tanggal.setText(TanggalWaktu.tanggalSekarang().format(TANGGAL_TAMPIL));
        String nomor = "INV-" + TanggalWaktu.tanggalSekarang().getYear() + "-"
                + String.format("%04d", (System.currentTimeMillis() / 1000) % 10000);
        nomorNota.setText(nomor);
    }

    private JPanel buatIsi() {
        JPanel isi = Ui.transparan(null);
        isi.setLayout(new BoxLayout(isi, BoxLayout.Y_AXIS));
        isi.setBorder(BorderFactory.createEmptyBorder(Tema.skala(16), Tema.skala(20),
                Tema.skala(16), Tema.skala(20)));

        Chip info = new Chip("Pembelian tidak mengubah tanggal kedaluwarsa", Ikon.INFO,
                Tema.PERMUKAAN, Tema.TEKS_LEMBUT, Tema.GARIS, Tema.AKSEN, 20, 9.25f, 11, 6, 14);
        // Bungkus berukuran tetap: BoxLayout pada baris judul mengecilkan tinggi komponen
        // non-kontainer, sehingga pipih kalau chip dipasang langsung.
        JPanel wadahInfo = Ui.transparan(new BorderLayout());
        wadahInfo.add(info, BorderLayout.CENTER);
        Dimension ukuranInfo = new Dimension(info.getPreferredSize().width, Tema.skala(20));
        wadahInfo.setPreferredSize(ukuranInfo);
        wadahInfo.setMinimumSize(ukuranInfo);
        wadahInfo.setMaximumSize(ukuranInfo);
        JPanel aksi = Ui.baris(wadahInfo);
        JPanel kepala = Ui.judulLayar("Stok masuk · konversi dus ke pcs & moving average HPP",
                "Pembelian / Stok Masuk", aksi);
        kepala.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(64)));
        isi.add(kepala);
        isi.add(Ui.jarak(16));

        isi.add(buatKepalaNota());
        isi.add(Ui.jarak(20));
        isi.add(buatTabel());
        isi.add(Ui.jarak(8));
        isi.add(buatKaki());
        return isi;
    }

    private JPanel buatKepalaNota() {
        PanelBulat kartu = Ui.kartu(14);
        kartu.setBorder(BorderFactory.createEmptyBorder(Tema.skala(13), Tema.skala(18),
                Tema.skala(16), Tema.skala(18)));
        kartu.setLayout(new GridBagLayout());

        JPanel supplierCol = kolomIsian("Supplier", bidangPilihan(pilihSupplier, 30, 9), 1.42);
        JPanel tanggalCol = kolomIsian("Tanggal Nota", bidangTanggal(), 1.0);
        JPanel notaCol = kolomIsian("Nomor Nota Grosir", bidangBulat(nomorNota, 30, 9), 1.0);
        JPanel metodeCol = kolomIsian("Metode Bayar", bidangPilihan(metodeBayar, 30, 9), 1.0);

        JPanel[] kolom = {supplierCol, tanggalCol, notaCol, metodeCol};
        for (int i = 0; i < kolom.length; i++) {
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.gridx = i;
            gbc.gridy = 0;
            gbc.weightx = i == 0 ? 1.42 : 1.0;
            gbc.fill = GridBagConstraints.HORIZONTAL;
            gbc.anchor = GridBagConstraints.NORTHWEST;
            gbc.insets = new Insets(0, 0, 0, i == kolom.length - 1 ? 0 : Tema.skala(16));
            kartu.add(kolom[i], gbc);
        }

        kartu.setPreferredSize(new Dimension(0, Tema.skala(88)));
        kartu.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(88)));
        return kartu;
    }

    /** Satu kolom formulir: label kecil di atas dan bidang isian di bawahnya. */
    private JPanel kolomIsian(String label, JPanel isian, double bobot) {
        JPanel kol = Ui.transparan(null);
        kol.setLayout(new BorderLayout());
        JLabel l = Ui.label(label, true, 9f, Tema.TEKS);
        l.setBorder(BorderFactory.createEmptyBorder(0, 0, Tema.skala(7), 0));
        kol.add(l, BorderLayout.NORTH);
        kol.add(isian, BorderLayout.CENTER);
        kol.putClientProperty("bobot", bobot);
        return kol;
    }

    /** Bidang tanggal dengan ikon kalender di ujung kanan seperti foto acuan. */
    private JPanel bidangTanggal() {
        JPanel kotak = bidangBulat(tanggal, 30, 9);
        JLabel ikon = new JLabel(Ikon.KALENDER.ikon(14, Tema.TEKS_REDUP));
        kotak.add(ikon, BorderLayout.EAST);
        return kotak;
    }

    private JPanel buatTabel() {
        PanelBulat kartu = new PanelBulat(12, Tema.PERMUKAAN, Tema.GARIS_KARTU);
        kartu.setLayout(new BorderLayout());

        JPanel kepala = Ui.transparan(new GridBagLayout());
        kepala.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.GARIS),
                BorderFactory.createEmptyBorder(Tema.skala(14), Tema.skala(14),
                        Tema.skala(14), Tema.skala(14))));
        String[] judul = {"No", "Produk", "Satuan", "Qty", "Harga Beli", "Subtotal", "Hapus"};
        int[] bobot = {3, 32, 13, 7, 13, 13, 5};
        for (int i = 0; i < judul.length; i++) {
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.gridx = i;
            gbc.weightx = bobot[i];
            gbc.fill = GridBagConstraints.HORIZONTAL;
            gbc.insets = new Insets(0, 0, 0, Tema.skala(6));
            JLabel l = Ui.label(judul[i], true, 9f, Tema.TEKS_REDUP);
            if (i >= 3) {
                l.setHorizontalAlignment(SwingConstants.RIGHT);
            }
            lebarkanNol(l);
            kepala.add(l, gbc);
        }

        panelBaris.setLayout(new BoxLayout(panelBaris, BoxLayout.Y_AXIS));
        JPanel isiBaris = Ui.transparan(new BorderLayout());
        isiBaris.add(panelBaris, BorderLayout.NORTH);
        JScrollPane scroll = Ui.gulung(isiBaris);
        scroll.getViewport().setBackground(Tema.PERMUKAAN);
        // Sembunyikan lebar scrollbar agar lebar baris sama persis dengan baris judul;
        // gulir tetap bekerja lewat roda mouse saat baris banyak.
        scroll.getVerticalScrollBar().setPreferredSize(new Dimension(0, 0));

        JPanel tengah = Ui.transparan(new BorderLayout());
        tengah.add(kepala, BorderLayout.NORTH);
        tengah.add(scroll, BorderLayout.CENTER);

        PanelBulat bawah = new PanelBulat(10, Tema.PERMUKAAN_LEMBUT, null);
        bawah.setLayout(new BorderLayout());
        bawah.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Tema.GARIS),
                BorderFactory.createEmptyBorder(Tema.skala(7), Tema.skala(14),
                        Tema.skala(7), Tema.skala(14))));
        pilihProduk.setFont(Tema.huruf(Font.PLAIN, 9.5f));
        pilihProduk.setPreferredSize(new Dimension(Tema.skala(295), Tema.skala(30)));
        TombolBulat tambah = new TombolBulat("Tambah Baris", Ikon.TAMBAH.ikon(13, Tema.AKSEN),
                Tema.PERMUKAAN, Tema.AKSEN, Tema.GARIS, 7, 30, 9.25f, 0f);
        tambah.addActionListener(e -> tambahBaris());
        JPanel kiri = Ui.baris(pilihProduk, Box.createHorizontalStrut(Tema.skala(8)), tambah);
        bawah.add(kiri, BorderLayout.WEST);
        bawah.add(Ui.label("HPP Moving Average diperbarui otomatis saat disimpan",
                false, 8.5f, Tema.TEKS_REDUP), BorderLayout.EAST);

        kartu.add(tengah, BorderLayout.CENTER);
        kartu.add(bawah, BorderLayout.SOUTH);
        // Tinggi lentur: kartu mengisi sisa ruang vertikal agar kaki tetap menempel di bawah.
        kartu.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        kartu.setPreferredSize(new Dimension(0, Tema.skala(461)));
        return kartu;
    }

    private JPanel buatKaki() {
        PanelBulat kartu = Ui.kartu(12);
        kartu.setLayout(new BorderLayout());
        kartu.setBorder(BorderFactory.createEmptyBorder(Tema.skala(11), Tema.skala(16),
                Tema.skala(11), Tema.skala(16)));
        kartu.setPreferredSize(new Dimension(Tema.skala(100), Tema.skala(56)));
        kartu.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(56)));
        JPanel kiri = Ui.transparan(null);
        kiri.setLayout(new BoxLayout(kiri, BoxLayout.Y_AXIS));
        kiri.add(infoKaki);
        kiri.add(pesan);
        JPanel kanan = Ui.transparan(null);
        kanan.setLayout(new BoxLayout(kanan, BoxLayout.X_AXIS));
        kanan.add(Ui.label("TOTAL NILAI", true, 9f, Tema.TEKS_LEMBUT));
        kanan.add(Box.createHorizontalStrut(Tema.skala(10)));
        kanan.add(totalKaki);
        kanan.add(Box.createHorizontalStrut(Tema.skala(16)));
        TombolBulat batal = new TombolBulat("Batal", null, Tema.PERMUKAAN, Tema.TEKS_LEMBUT,
                Tema.GARIS, 7, 34, 9.75f, 0f);
        batal.addActionListener(e -> {
            baris.clear();
            renderBaris();
        });
        kanan.add(batal);
        kanan.add(Box.createHorizontalStrut(Tema.skala(8)));
        kanan.add(tombolSimpan);
        kartu.add(kiri, BorderLayout.WEST);
        kartu.add(kanan, BorderLayout.EAST);
        return kartu;
    }

    @Override
    public void muatUlang() {
        if (sedangMemuat) {
            return;
        }
        sedangMemuat = true;
        new SwingWorker<Data, Void>() {
            @Override
            protected Data doInBackground() {
                List<Supplier> s = konteks.master().cariSupplier("");
                List<Produk> p = konteks.master().cariProdukAktif(null, null, Integer.MAX_VALUE, 0);
                return new Data(s, p);
            }

            @Override
            protected void done() {
                sedangMemuat = false;
                try {
                    Data data = get();
                    supplier = data.supplier();
                    produk = data.produk();
                    isiSupplier();
                    isiProduk();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    pesan.setText("Gagal memuat data: " + pesan(e.getCause()));
                    pesan.setForeground(Tema.BAHAYA);
                }
            }
        }.execute();
    }

    private record Data(List<Supplier> supplier, List<Produk> produk) {
    }

    private void isiSupplier() {
        String sebelumnya = (String) pilihSupplier.getSelectedItem();
        pilihSupplier.removeAllItems();
        for (Supplier s : supplier) {
            if (s.isAktif()) {
                pilihSupplier.addItem(s.getNama());
            }
        }
        if (sebelumnya != null) {
            pilihSupplier.setSelectedItem(sebelumnya);
        }
    }

    private void isiProduk() {
        pilihProduk.removeAllItems();
        for (Produk p : produk) {
            pilihProduk.addItem(labelProduk(p));
        }
    }

    private static String labelProduk(Produk p) {
        int rasio = p.getRasioKonversi() == null ? 1 : p.getRasioKonversi();
        return p.getNama() + (rasio > 1 ? " (Dus · " + rasio + " pcs)" : " (Pcs)");
    }

    private void tambahBaris() {
        int indeks = pilihProduk.getSelectedIndex();
        if (indeks < 0 || indeks >= produk.size()) {
            return;
        }
        Produk p = produk.get(indeks);
        Baris b = new Baris(p);
        baris.add(b);
        renderBaris();
        panelBaris.scrollRectToVisible(panelBaris.getComponent(panelBaris.getComponentCount() - 1).getBounds());
    }

    private void renderBaris() {
        panelBaris.removeAll();
        for (int i = 0; i < baris.size(); i++) {
            panelBaris.add(buatBaris(baris.get(i), i));
        }
        if (baris.isEmpty()) {
            JLabel kosong = Ui.label("Belum ada baris. Pilih produk lalu klik Tambah Baris.",
                    false, 9.5f, Tema.TEKS_REDUP);
            kosong.setBorder(BorderFactory.createEmptyBorder(Tema.skala(22), Tema.skala(14),
                    Tema.skala(22), Tema.skala(14)));
            panelBaris.add(kosong);
        }
        perbaruiTotal();
        panelBaris.revalidate();
        panelBaris.repaint();
    }

    private JPanel buatBaris(Baris b, int indeks) {
        Produk p = b.produk;
        JPanel barisPanel = Ui.transparan(new GridBagLayout());
        barisPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.GARIS_TABEL),
                BorderFactory.createEmptyBorder(Tema.skala(7), Tema.skala(14),
                        Tema.skala(7), Tema.skala(14))));
        int[] bobot = {3, 32, 13, 7, 13, 13, 5};

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(0, 0, 0, Tema.skala(6));

        gbc.gridx = 0;        gbc.weightx = bobot[0];
        JLabel nomor = Ui.label(String.valueOf(indeks + 1), false, 9f, Tema.TEKS_REDUP);
        lebarkanNol(nomor);
        barisPanel.add(nomor, gbc);

        gbc.gridx = 1;
        gbc.weightx = bobot[1];
        JPanel teks = Ui.transparan(null);
        teks.setLayout(new BoxLayout(teks, BoxLayout.Y_AXIS));
        teks.add(Ui.label(p.getNama(), true, 9.5f, Tema.TEKS));
        JLabel tambahan = Ui.label("+0 pcs ke stok", false, 8.25f, Tema.TEKS_REDUP);
        teks.add(tambahan);
        lebarkanNol(teks);
        barisPanel.add(teks, gbc);

        gbc.gridx = 2;
        gbc.weightx = bobot[2];
        JPanel satuan = bidangSatuan(b);
        lebarkanNol(satuan);
        barisPanel.add(satuan, gbc);

        gbc.gridx = 3;
        gbc.weightx = bobot[3];
        JTextField qty = bidangAngka(b.qty, nilai -> {
            b.qty = nilai;
            perbaruiTambahan(b, tambahan);
            perbaruiTotal();
        }, SwingConstants.CENTER);
        qty.setPreferredSize(new Dimension(Tema.skala(62), Tema.skala(26)));
        JPanel wadahQty = bidangKanan(qty);
        lebarkanNol(wadahQty);
        barisPanel.add(wadahQty, gbc);

        gbc.gridx = 4;
        gbc.weightx = bobot[4];
        JTextField harga = bidangAngka(b.harga, nilai -> {
            b.harga = nilai;
            perbaruiTotal();
        }, SwingConstants.RIGHT);
        harga.setPreferredSize(new Dimension(Tema.skala(99), Tema.skala(26)));
        JPanel wadahHarga = bidangKanan(harga);
        lebarkanNol(wadahHarga);
        barisPanel.add(wadahHarga, gbc);

        gbc.gridx = 5;
        gbc.weightx = bobot[5];
        b.labelSubtotal.setHorizontalAlignment(SwingConstants.RIGHT);
        lebarkanNol(b.labelSubtotal);
        barisPanel.add(b.labelSubtotal, gbc);

        gbc.gridx = 6;
        gbc.weightx = bobot[6];
        TombolBulat hapus = new TombolBulat("", Ikon.HAPUS.ikon(14, Tema.TEKS_LEMBUT),
                Tema.PERMUKAAN, Tema.TEKS_LEMBUT, Tema.GARIS, 6, 28, 9f, 0f);
        hapus.setPreferredSize(new Dimension(Tema.skala(28), Tema.skala(28)));
        hapus.setMaximumSize(new Dimension(Tema.skala(28), Tema.skala(28)));
        hapus.addActionListener(e -> {
            baris.remove(b);
            renderBaris();
        });
        JPanel wadahHapus = Ui.transparan(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 0, 0));
        wadahHapus.add(hapus);
        lebarkanNol(wadahHapus);
        barisPanel.add(wadahHapus, gbc);

        perbaruiTambahan(b, tambahan);
        return barisPanel;
    }

    /**
     * Nol-kan lebar pilihan/minimum sel agar kolom tabel dibagi murni menurut bobot.
     *
     * <p>Dipakai bersama pada baris judul dan baris data sehingga posisi kolom selalu sama
     * berapa pun panjang nama produknya (foto acuan: judul "Satuan" sejajar pil "Dus · 24").
     */
    private static void lebarkanNol(javax.swing.JComponent komponen) {
        Dimension pref = komponen.getPreferredSize();
        komponen.setPreferredSize(new Dimension(0, pref.height));
        komponen.setMinimumSize(new Dimension(0, 0));
    }

    /** Wadah transparan yang memusatkan satu komponen (kotak qty/harga yang tidak melebar). */
    private static JPanel bidangTengah(javax.swing.JComponent isi) {
        JPanel wadah = Ui.transparan(new java.awt.FlowLayout(java.awt.FlowLayout.CENTER, 0, 0));
        wadah.add(isi);
        return wadah;
    }

    /** Wadah rata kanan agar tepi kanan isian sejajar dengan judul kolomnya (foto acuan). */
    private static JPanel bidangKanan(javax.swing.JComponent isi) {
        JPanel wadah = Ui.transparan(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 0, 0));
        wadah.add(isi);
        return wadah;
    }

    /** Pil satuan seperti "Dus · 24" pada kolom Satuan foto acuan. */
    private JPanel bidangSatuan(Baris b) {
        int rasio = b.produk.getRasioKonversi() == null ? 1 : b.produk.getRasioKonversi();
        String teks = "DUS".equals(b.satuan) && rasio > 1 ? "Dus · " + rasio : "Pcs";
        PanelBulat pil = new PanelBulat(8, Tema.PERMUKAAN, Tema.GARIS);
        pil.setLayout(new BorderLayout());
        pil.setBorder(BorderFactory.createEmptyBorder(Tema.skala(3), Tema.skala(10),
                Tema.skala(3), Tema.skala(10)));
        pil.add(Ui.label(teks, true, 8.75f, Tema.TEKS), BorderLayout.CENTER);
        pil.setPreferredSize(new Dimension(Tema.skala(72), Tema.skala(26)));
        JPanel wadah = Ui.transparan(new BorderLayout());
        wadah.add(pil, BorderLayout.WEST);
        return wadah;
    }

    private JTextField bidangAngka(String awal, java.util.function.Consumer<String> saatUbah,
                                   int perataan) {
        JTextField bidang = new JTextField(awal == null ? "" : awal);
        bidang.setFont(Tema.huruf(Font.BOLD, 9.5f));
        bidang.setForeground(Tema.TEKS);
        bidang.setHorizontalAlignment(perataan);
        bidang.setPreferredSize(new Dimension(0, Tema.skala(26)));
        bidang.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Tema.GARIS, 1, true),
                BorderFactory.createEmptyBorder(Tema.skala(3), Tema.skala(7),
                        Tema.skala(3), Tema.skala(7))));
        bidang.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                saatUbah.accept(bidang.getText());
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                saatUbah.accept(bidang.getText());
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                saatUbah.accept(bidang.getText());
            }
        });
        return bidang;
    }

    private void perbaruiTambahan(Baris b, JLabel label) {
        int qty = angka(b.qty);
        int pcs = hitungPcs(b, qty);
        label.setText("+" + pcs + " pcs ke stok");
    }

    private static int hitungPcs(Baris b, int qty) {
        if ("DUS".equals(b.satuan) && b.produk.getRasioKonversi() != null) {
            return qty * b.produk.getRasioKonversi();
        }
        return qty;
    }

    private void perbaruiTotal() {
        long total = 0;
        int totalPcs = 0;
        for (Baris b : baris) {
            int qty = angka(b.qty);
            Long hargaSen = Ui.parseRupiah(b.harga);
            long subtotal = hargaSen == null ? 0 : qty * hargaSen;
            b.labelSubtotal.setText(Ui.rupiah(subtotal));
            total += subtotal;
            totalPcs += hitungPcs(b, qty);
        }
        infoKaki.setText(baris.size() + " SKU · " + totalPcs + " unit pcs");
        totalKaki.setText(Ui.rupiah(total));
        tombolSimpan.setEnabled(!baris.isEmpty());
    }

    private static int angka(String teks) {
        try {
            return teks == null || teks.isBlank() ? 0 : Integer.parseInt(teks.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void simpan() {
        pesan.setForeground(Tema.BAHAYA);
        if (baris.isEmpty()) {
            pesan.setText("Tambahkan minimal satu baris pembelian.");
            return;
        }
        String namaSupplier = (String) pilihSupplier.getSelectedItem();
        Supplier sup = null;
        for (Supplier s : supplier) {
            if (s.isAktif() && s.getNama().equals(namaSupplier)) {
                sup = s;
                break;
            }
        }
        if (sup == null) {
            pesan.setText("Pilih supplier terlebih dahulu.");
            return;
        }
        if (nomorNota.getText() == null || nomorNota.getText().isBlank()) {
            pesan.setText("Nomor nota grosir wajib diisi.");
            return;
        }
        List<PembelianService.BarisNota> isi = new ArrayList<>();
        for (Baris b : baris) {
            int qty = angka(b.qty);
            Long hargaSen = Ui.parseRupiah(b.harga);
            if (qty <= 0) {
                pesan.setText("Qty setiap baris harus lebih dari nol.");
                return;
            }
            if (hargaSen == null || hargaSen <= 0) {
                pesan.setText("Harga beli setiap baris harus lebih dari nol.");
                return;
            }
            isi.add(new PembelianService.BarisNota(b.produk.getId(), b.satuan, qty, hargaSen, 0));
        }
        String tanggalIso = keIso(tanggal.getText());
        if (tanggalIso == null) {
            pesan.setText("Format tanggal harus dd/MM/yyyy.");
            return;
        }
        String metode = ((String) metodeBayar.getSelectedItem()).toUpperCase();
        if ("TUNAI".equals(metode)) {
            // sesuai nilai tersimpan
            metode = "TUNAI";
        } else if ("TRANSFER".equals(metode)) {
            metode = "TRANSFER";
        } else {
            metode = "KREDIT";
        }
        tombolSimpan.setEnabled(false);
        tombolSimpan.setText("MENYIMPAN…");
        String metodeFinal = metode;
        PembelianService.PermintaanNota permintaan = new PembelianService.PermintaanNota(
                sup.getId(), pengguna.getId(), tanggalIso, nomorNota.getText().trim(),
                metodeFinal, null, isi);
        new SwingWorker<PembelianService.HasilNota, Void>() {
            @Override
            protected PembelianService.HasilNota doInBackground() {
                return konteks.pembelian().catat(permintaan);
            }

            @Override
            protected void done() {
                tombolSimpan.setText("SIMPAN PEMBELIAN");
                tombolSimpan.setEnabled(!baris.isEmpty());
                try {
                    PembelianService.HasilNota hasil = get();
                    baris.clear();
                    renderBaris();
                    pesan.setForeground(Tema.SUKSES_TERANG);
                    pesan.setText("Nota #" + hasil.pembelianId() + " tersimpan · Total "
                            + Ui.rupiah(hasil.totalBayar()) + " · HPP diperbarui.");
                    isiTanggal();
                    muatUlang();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    pesan.setForeground(Tema.BAHAYA);
                    pesan.setText(pesan(e.getCause()));
                }
            }
        }.execute();
    }

    private static String keIso(String tampil) {
        try {
            return LocalDate.parse(tampil.trim(), TANGGAL_TAMPIL).toString();
        } catch (RuntimeException e) {
            return null;
        }
    }

    @Override
    public void setVisible(boolean terlihat) {
        super.setVisible(terlihat);
        if (terlihat) {
            muatUlang();
        }
    }

    private static String pesan(Throwable t) {
        return t == null || t.getMessage() == null ? "kesalahan tidak diketahui" : t.getMessage();
    }

    /** Satu baris nota; teks qty/harga disimpan apa adanya agar pengguna dapat mengetik bebas. */
    private static final class Baris {
        private final Produk produk;
        private String satuan;
        private String qty = "1";
        private String harga;
        private JLabel labelSubtotal = Ui.label("Rp 0", true, 9.5f, Tema.TEKS);

        Baris(Produk produk) {
            this.produk = produk;
            int rasio = produk.getRasioKonversi() == null ? 1 : produk.getRasioKonversi();
            long perSatuanSen = produk.getHppTerkini() * rasio;
            long perSatuanRupiah = Math.round(perSatuanSen / 100.0);
            this.harga = Ui.angkaRupiah(perSatuanRupiah * 100);
            this.satuan = rasio > 1 ? "DUS" : "PCS";
        }
    }
}
