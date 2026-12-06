package com.sikasir.stok.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;

import com.sikasir.stok.KonteksAplikasi;
import com.sikasir.stok.model.Kategori;
import com.sikasir.stok.model.Produk;
import com.sikasir.stok.model.User;
import com.sikasir.stok.service.PenjualanService;

/** L03 POS Kasir: grid produk 4 kolom + keranjang cepat, uang pas, kembalian hijau. */
public class PanelPOS extends JPanel implements Layar {

    private final KonteksAplikasi konteks;
    private final User pengguna;

    private final Map<Long, Integer> keranjang = new LinkedHashMap<>();
    private List<Produk> semuaProduk = List.of();
    private final Map<Long, Kategori> kategoriPerId = new LinkedHashMap<>();
    private Long kategoriTerpilih;
    private String kataCari = "";
    private long nomorTrx = 1;
    private boolean adaSesi;

    private final JLabel labelJumlahProduk = Ui.label("0 produk ditampilkan", false, 8.75f, Tema.TEKS_REDUP);
    private final JPanel panelChip = Ui.transparan(new FlowLayout(FlowLayout.LEFT, Tema.skala(8), 0));
    private final JPanel panelGrid = Ui.transparan(new GridLayout(0, 4, Tema.skala(11), Tema.skala(11)));
    private final JPanel wadahGrid = Ui.transparan(new BorderLayout());
    private final JLabel labelNomor = Ui.label("#TRX-0001", true, 15.5f, Tema.TEKS);
    private final Chip chipItem = new Chip("0 item", null, Tema.BIRU_LEMBUT, Tema.AKSEN_GELAP,
            null, Tema.AKSEN, 20, 8.5f, 8, 3);
    private final JPanel panelItem = Ui.transparan(null);
    private final JLabel labelSubtotal = Ui.label("Rp 0", true, 10.25f, Tema.TEKS);
    private final JLabel labelTotal = Ui.label("Rp 0", true, 20f, Tema.TEKS);
    private final JTextField inputBayar = new JTextField();
    private final JLabel labelKembalian = Ui.label("Rp 0", true, 11.5f, Tema.SUKSES_TERANG);
    private final JLabel labelKembalianJudul = Ui.label("Kembalian", true, 9.5f, Tema.SUKSES_TERANG);
    private final PanelBulat panelKembalian = new PanelBulat(8, Tema.HIJAU_LEMBUT, Tema.HIJAU_GARIS);
    private final TombolBulat tombolBayar;
    private final TombolBulat tombolCetak;
    private final JLabel pesan = Ui.label(" ", false, 8.75f, Tema.TEKS_REDUP);
    private final JLabel peringatanSesi = Ui.label(" ", false, 8.75f, Tema.KUNING);
    private final KolomCari cari = new KolomCari("Cari nama produk atau scan barcode (F2)…", teks -> {
        kataCari = teks == null ? "" : teks.trim().toLowerCase();
        renderGrid();
    });
    private boolean sedangMemuat;

    public PanelPOS(KonteksAplikasi konteks, User pengguna) {
        this.konteks = konteks;
        this.pengguna = pengguna;
        setOpaque(false);
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(Tema.skala(12), Tema.skala(16),
                Tema.skala(12), Tema.skala(16)));

        tombolBayar = new TombolBulat("BAYAR / SELESAI", Ikon.KASIR.ikon(17, Color.WHITE),
                Tema.AKSEN, Color.WHITE, null, 10, 72, 12f, 0.02f);
        tombolBayar.addActionListener(e -> bayar());
        tombolCetak = new TombolBulat("Cetak Struk", Ikon.PRINTER.ikon(15, Tema.TEKS_LEMBUT),
                Tema.PERMUKAAN, Tema.TEKS_LEMBUT, Tema.GARIS, 9, 34, 10f, 0f);
        tombolCetak.setEnabled(false);
        tombolCetak.setToolTipText("Pratinjau struk dibangun pada F4.3.");

        JPanel duaKolom = Ui.transparan(new BorderLayout(Tema.skala(16), 0));
        duaKolom.add(buatKiri(), BorderLayout.CENTER);
        duaKolom.add(buatKeranjang(), BorderLayout.EAST);
        add(duaKolom, BorderLayout.CENTER);
        renderKeranjang();
    }

    private JPanel buatKiri() {
        JPanel atas = Ui.transparan(null);
        atas.setLayout(new BoxLayout(atas, BoxLayout.Y_AXIS));

        JPanel barCari = Ui.transparan(new BorderLayout());
        barCari.add(cari, BorderLayout.CENTER);
        JLabel lambangDaftar = new JLabel(Ikon.KOTAK.ikon(14, Tema.TEKS_REDUP));
        JPanel kanan = Ui.transparan(null);
        kanan.setLayout(new BoxLayout(kanan, BoxLayout.X_AXIS));
        kanan.add(lambangDaftar);
        kanan.add(Box.createHorizontalStrut(Tema.skala(6)));
        kanan.add(labelJumlahProduk);
        kanan.setBorder(BorderFactory.createEmptyBorder(0, Tema.skala(14), 0, Tema.skala(2)));
        barCari.add(kanan, BorderLayout.EAST);
        barCari.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(38)));
        atas.add(barCari);
        atas.add(Ui.jarak(12));

        panelChip.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(32)));
        atas.add(panelChip);

        JPanel kiri = Ui.transparan(new BorderLayout());
        kiri.add(atas, BorderLayout.NORTH);
        JPanel bungkusGrid = Ui.transparan(new BorderLayout());
        bungkusGrid.setBorder(BorderFactory.createEmptyBorder(Tema.skala(12), 0, 0, 0));
        bungkusGrid.add(wadahGrid, BorderLayout.NORTH);
        kiri.add(Ui.gulung(bungkusGrid), BorderLayout.CENTER);
        return kiri;
    }

    private JPanel buatKeranjang() {
        PanelBulat kartu = new PanelBulat(14, Tema.PERMUKAAN, Tema.GARIS_KARTU);
        kartu.setLayout(new BorderLayout());
        kartu.setPreferredSize(new Dimension(Tema.skala(366), 0));
        kartu.setMinimumSize(new Dimension(Tema.skala(330), 0));

        // Kepala keranjang
        JPanel kepala = Ui.transparan(new BorderLayout());
        kepala.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.GARIS_TABEL),
                BorderFactory.createEmptyBorder(Tema.skala(14), Tema.skala(16),
                        Tema.skala(12), Tema.skala(16))));
        JPanel kiriKepala = Ui.transparan(null);
        kiriKepala.setLayout(new BoxLayout(kiriKepala, BoxLayout.X_AXIS));
        kiriKepala.add(labelNomor);
        kiriKepala.add(Box.createHorizontalStrut(Tema.skala(8)));
        kiriKepala.add(chipItem);
        JButton kosongkan = tautan("Kosongkan", Tema.AKSEN);
        kosongkan.addActionListener(e -> kosongkan());
        kepala.add(kiriKepala, BorderLayout.WEST);
        kepala.add(kosongkan, BorderLayout.EAST);

        // Daftar item
        panelItem.setLayout(new BoxLayout(panelItem, BoxLayout.Y_AXIS));
        JPanel bungkusItem = Ui.transparan(new BorderLayout());
        bungkusItem.add(panelItem, BorderLayout.NORTH);
        JScrollPane scrollItem = Ui.gulung(bungkusItem);
        scrollItem.getViewport().setBackground(Tema.PERMUKAAN);

        // Kaki keranjang
        JPanel kaki = Ui.transparan(null);
        kaki.setLayout(new BoxLayout(kaki, BoxLayout.Y_AXIS));
        kaki.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Tema.GARIS_TABEL),
                BorderFactory.createEmptyBorder(Tema.skala(10), Tema.skala(16),
                        Tema.skala(14), Tema.skala(16))));

        JPanel subtotal = Ui.transparan(new BorderLayout());
        subtotal.add(Ui.label("Subtotal", false, 9.5f, Tema.TEKS_LEMBUT), BorderLayout.WEST);
        subtotal.add(labelSubtotal, BorderLayout.EAST);
        kaki.add(subtotal);
        kaki.add(Ui.jarak(6));

        JPanel total = Ui.transparan(new BorderLayout());
        total.add(Ui.label("TOTAL", true, 10.5f, Tema.TEKS), BorderLayout.WEST);
        total.add(labelTotal, BorderLayout.EAST);
        kaki.add(total);
        kaki.add(Ui.jarak(9));

        kaki.add(Ui.label("Uang Bayar", false, 9f, Tema.TEKS_LEMBUT));
        kaki.add(Ui.jarak(4));

        PanelBulat wadahBayar = new PanelBulat(8, Tema.PERMUKAAN, Tema.AKSEN);
        wadahBayar.setLayout(new BorderLayout());
        wadahBayar.setBorder(BorderFactory.createEmptyBorder(Tema.skala(3), Tema.skala(10),
                Tema.skala(3), Tema.skala(10)));
        wadahBayar.add(Ui.label("Rp", false, 9.5f, Tema.TEKS_REDUP), BorderLayout.WEST);
        inputBayar.setOpaque(false);
        inputBayar.setBorder(BorderFactory.createEmptyBorder(0, Tema.skala(8), 0, 0));
        inputBayar.setFont(Tema.huruf(Font.BOLD, 13f));
        inputBayar.setForeground(Tema.TEKS);
        inputBayar.setHorizontalAlignment(JTextField.RIGHT);
        inputBayar.putClientProperty("JTextField.placeholderText", "0");
        inputBayar.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                perbaruiKembalian();
            }

            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                perbaruiKembalian();
            }

            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                perbaruiKembalian();
            }
        });
        wadahBayar.add(inputBayar, BorderLayout.CENTER);
        wadahBayar.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(36)));
        kaki.add(wadahBayar);
        kaki.add(Ui.jarak(7));

        JPanel cepat = Ui.transparan(new GridLayout(1, 3, Tema.skala(6), 0));
        cepat.add(tombolCepat("Uang Pas", () -> isiBayar(totalSekarang())));
        cepat.add(tombolCepat("Rp 50.000", () -> isiBayar(5_000_000)));
        cepat.add(tombolCepat("Rp 100.000", () -> isiBayar(10_000_000)));
        cepat.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(26)));
        kaki.add(cepat);
        kaki.add(Ui.jarak(8));

        panelKembalian.setLayout(new BorderLayout());
        panelKembalian.setBorder(BorderFactory.createEmptyBorder(Tema.skala(6), Tema.skala(10),
                Tema.skala(6), Tema.skala(10)));
        JPanel kiriKembali = Ui.transparan(null);
        kiriKembali.setLayout(new BoxLayout(kiriKembali, BoxLayout.X_AXIS));
        kiriKembali.add(new JLabel(Ikon.CENTANG.ikon(14, Tema.SUKSES_TERANG)));
        kiriKembali.add(Box.createHorizontalStrut(Tema.skala(5)));
        kiriKembali.add(labelKembalianJudul);
        panelKembalian.add(kiriKembali, BorderLayout.WEST);
        panelKembalian.add(labelKembalian, BorderLayout.EAST);
        panelKembalian.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(32)));
        kaki.add(panelKembalian);
        kaki.add(Ui.jarak(9));

        tombolBayar.selebarInduk();
        kaki.add(tombolBayar);
        kaki.add(Ui.jarak(6));
        tombolCetak.selebarInduk();
        kaki.add(tombolCetak);
        kaki.add(Ui.jarak(4));
        peringatanSesi.setHorizontalAlignment(SwingConstants.CENTER);
        pesan.setHorizontalAlignment(SwingConstants.CENTER);
        kaki.add(peringatanSesi);
        kaki.add(pesan);

        kartu.add(kepala, BorderLayout.NORTH);
        kartu.add(scrollItem, BorderLayout.CENTER);
        kartu.add(kaki, BorderLayout.SOUTH);
        return kartu;
    }

    private static JButton tautan(String teks, Color warna) {
        JButton b = new JButton(teks);
        b.setFont(Tema.huruf(Font.BOLD, 9.25f));
        b.setForeground(warna);
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createEmptyBorder());
        return b;
    }

    private TombolBulat tombolCepat(String teks, Runnable aksi) {
        TombolBulat b = new TombolBulat(teks, null, Tema.PERMUKAAN, Tema.TEKS, Tema.GARIS, 7, 26, 8.75f, 0f);
        b.addActionListener(e -> aksi.run());
        return b;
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
                List<Kategori> kategori = konteks.master().daftarKategoriAktif();
                List<Produk> produk = konteks.master().cariProdukAktif(null, null, Integer.MAX_VALUE, 0);
                boolean sesi = konteks.sesi().sesiAktif() != null;
                long nomor = konteks.penjualan().nomorBerikutnya();
                return new Data(kategori, produk, sesi, nomor);
            }

            @Override
            protected void done() {
                sedangMemuat = false;
                try {
                    Data data = get();
                    semuaProduk = data.produk();
                    kategoriPerId.clear();
                    for (Kategori k : data.kategori()) {
                        kategoriPerId.put(k.getId(), k);
                    }
                    adaSesi = data.sesi();
                    nomorTrx = data.nomor();
                    labelNomor.setText(Ui.nomorTrx(nomorTrx));
                    renderChipKategori();
                    renderGrid();
                    terapkanStatusSesi();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    pesan.setText("Gagal memuat produk: " + pesan(e.getCause()));
                    pesan.setForeground(Tema.BAHAYA);
                }
            }
        }.execute();
    }

    private record Data(List<Kategori> kategori, List<Produk> produk, boolean sesi, long nomor) {
    }

    private void renderChipKategori() {
        panelChip.removeAll();
        ChipKategori semua = new ChipKategori("Semua", null);
        semua.setAktif(kategoriTerpilih == null);
        semua.addActionListener(e -> pilihKategori(null));
        panelChip.add(semua);
        for (Kategori k : kategoriPerId.values()) {
            Color warna = Ui.dariHex(k.getWarnaHex(), Tema.TEKS_REDUP);
            ChipKategori chip = new ChipKategori(k.getNama(), warna);
            chip.setAktif(kategoriTerpilih != null && kategoriTerpilih == k.getId());
            chip.addActionListener(e -> pilihKategori(k.getId()));
            panelChip.add(chip);
        }
        panelChip.revalidate();
        panelChip.repaint();
    }

    private void pilihKategori(Long id) {
        kategoriTerpilih = id;
        renderChipKategori();
        renderGrid();
    }

    private void renderGrid() {
        panelGrid.removeAll();
        List<Produk> tampil = new ArrayList<>();
        for (Produk p : semuaProduk) {
            if (kategoriTerpilih != null && p.getKategoriId() != kategoriTerpilih) {
                continue;
            }
            if (!kataCari.isEmpty()) {
                String nama = p.getNama() == null ? "" : p.getNama().toLowerCase();
                String barcode = p.getBarcode() == null ? "" : p.getBarcode().toLowerCase();
                if (!nama.contains(kataCari) && !barcode.contains(kataCari)) {
                    continue;
                }
            }
            tampil.add(p);
        }
        for (Produk p : tampil) {
            Kategori k = kategoriPerId.get(p.getKategoriId());
            Color warna = k == null ? Tema.TEKS_REDUP : Ui.dariHex(k.getWarnaHex(), Tema.TEKS_REDUP);
            TileProdukButton tile = new TileProdukButton(p, warna);
            tile.setKategori(k == null ? "Tanpa kategori" : k.getNama(), warna);
            tile.setPreferredSize(new Dimension(0, Tema.skala(176)));
            tile.addActionListener(e -> tambahKeKeranjang(p));
            panelGrid.add(tile);
        }
        labelJumlahProduk.setText(tampil.size() + " produk ditampilkan");
        if (tampil.isEmpty()) {
            JLabel kosong = Ui.label("Tidak ada produk yang cocok dengan pencarian.",
                    false, 10.5f, Tema.TEKS_REDUP);
            kosong.setBorder(BorderFactory.createEmptyBorder(Tema.skala(18), 0, 0, 0));
            panelGrid.add(kosong);
        }
        wadahGrid.removeAll();
        wadahGrid.add(panelGrid, BorderLayout.CENTER);
        wadahGrid.revalidate();
        wadahGrid.repaint();
    }

    private void tambahKeKeranjang(Produk produk) {
        if (produk.getStokPcs() <= 0) {
            tampilkanPesan("Stok '" + produk.getNama() + "' habis.", true);
            return;
        }
        int qty = keranjang.getOrDefault(produk.getId(), 0);
        if (qty + 1 > produk.getStokPcs()) {
            tampilkanPesan("Stok '" + produk.getNama() + "' tidak cukup (sisa "
                    + produk.getStokPcs() + " pcs).", true);
            return;
        }
        keranjang.put(produk.getId(), qty + 1);
        tampilkanPesan(" ", false);
        renderKeranjang();
    }

    private void ubahQty(Produk produk, int delta) {
        int qty = keranjang.getOrDefault(produk.getId(), 0) + delta;
        if (qty <= 0) {
            keranjang.remove(produk.getId());
        } else if (qty > produk.getStokPcs()) {
            tampilkanPesan("Stok '" + produk.getNama() + "' tidak cukup (sisa "
                    + produk.getStokPcs() + " pcs).", true);
            return;
        } else {
            keranjang.put(produk.getId(), qty);
        }
        renderKeranjang();
    }

    private Produk produkId(long id) {
        for (Produk p : semuaProduk) {
            if (p.getId() == id) {
                return p;
            }
        }
        return null;
    }

    private void renderKeranjang() {
        panelItem.removeAll();
        int jumlah = 0;
        for (Map.Entry<Long, Integer> e : keranjang.entrySet()) {
            Produk p = produkId(e.getKey());
            if (p == null) {
                continue;
            }
            jumlah += e.getValue();
            panelItem.add(barisKeranjang(p, e.getValue()));
        }
        if (keranjang.isEmpty()) {
            JLabel kosong = Ui.label("Keranjang masih kosong. Klik produk untuk menambah.",
                    false, 9.5f, Tema.TEKS_REDUP);
            kosong.setBorder(BorderFactory.createEmptyBorder(Tema.skala(18), Tema.skala(16),
                    Tema.skala(18), Tema.skala(16)));
            panelItem.add(kosong);
        }
        chipItem.setTeks(jumlah + " item");
        long total = totalSekarang();
        labelSubtotal.setText(Ui.rupiah(total));
        labelTotal.setText(Ui.rupiah(total));
        tombolBayar.setEnabled(adaSesi && !keranjang.isEmpty());
        perbaruiKembalian();
        panelItem.revalidate();
        panelItem.repaint();
    }

    private JPanel barisKeranjang(Produk p, int qty) {
        JPanel baris = Ui.transparan(new BorderLayout());
        baris.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.GARIS_TABEL),
                BorderFactory.createEmptyBorder(Tema.skala(10), Tema.skala(16),
                        Tema.skala(10), Tema.skala(16))));

        JPanel teks = Ui.transparan(null);
        teks.setLayout(new BoxLayout(teks, BoxLayout.Y_AXIS));
        teks.add(Ui.label(p.getNama(), true, 9.75f, Tema.TEKS));
        teks.add(Ui.label(Ui.rupiah(p.getHargaJual()) + " / pcs", false, 8.5f, Tema.TEKS_REDUP));

        JPanel stepper = Ui.transparan(null);
        stepper.setLayout(new BoxLayout(stepper, BoxLayout.X_AXIS));
        TombolBulat kurang = new TombolBulat("−", null, Tema.PERMUKAAN, Tema.TEKS, Tema.GARIS, 6, 24, 11f, 0f);
        kurang.setPreferredSize(new Dimension(Tema.skala(26), Tema.skala(24)));
        kurang.setMaximumSize(new Dimension(Tema.skala(26), Tema.skala(24)));
        kurang.addActionListener(e -> ubahQty(p, -1));
        JLabel qtyLabel = Ui.label(String.valueOf(qty), true, 10f, Tema.TEKS);
        qtyLabel.setPreferredSize(new Dimension(Tema.skala(24), Tema.skala(24)));
        qtyLabel.setHorizontalAlignment(SwingConstants.CENTER);
        qtyLabel.setMaximumSize(new Dimension(Tema.skala(24), Tema.skala(24)));
        TombolBulat tambah = new TombolBulat("+", null, Tema.PERMUKAAN, Tema.TEKS, Tema.GARIS, 6, 24, 11f, 0f);
        tambah.setPreferredSize(new Dimension(Tema.skala(26), Tema.skala(24)));
        tambah.setMaximumSize(new Dimension(Tema.skala(26), Tema.skala(24)));
        tambah.addActionListener(e -> ubahQty(p, 1));
        stepper.add(kurang);
        stepper.add(qtyLabel);
        stepper.add(tambah);

        JLabel subtotal = Ui.label(Ui.rupiah((long) qty * p.getHargaJual()), true, 9.75f, Tema.TEKS);
        subtotal.setPreferredSize(new Dimension(Tema.skala(78), Tema.skala(24)));
        subtotal.setHorizontalAlignment(SwingConstants.RIGHT);

        JPanel kanan = Ui.transparan(null);
        kanan.setLayout(new BoxLayout(kanan, BoxLayout.X_AXIS));
        kanan.add(stepper);
        kanan.add(Box.createHorizontalStrut(Tema.skala(10)));
        kanan.add(subtotal);

        baris.add(teks, BorderLayout.CENTER);
        baris.add(kanan, BorderLayout.EAST);
        baris.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(54)));
        return baris;
    }

    private long totalSekarang() {
        long total = 0;
        for (Map.Entry<Long, Integer> e : keranjang.entrySet()) {
            Produk p = produkId(e.getKey());
            if (p != null) {
                total += (long) e.getValue() * p.getHargaJual();
            }
        }
        return total;
    }

    private void isiBayar(long sen) {
        inputBayar.setText(sen <= 0 ? "" : Ui.angkaRupiah(sen));
    }

    private void kosongkan() {
        keranjang.clear();
        inputBayar.setText("");
        tampilkanPesan(" ", false);
        renderKeranjang();
    }

    private void perbaruiKembalian() {
        long total = totalSekarang();
        Long bayar = Ui.parseRupiah(inputBayar.getText());
        if (bayar == null) {
            panelKembalian.setIsi(Tema.HIJAU_LEMBUT);
            panelKembalian.setGaris(Tema.HIJAU_GARIS);
            labelKembalianJudul.setText("Kembalian");
            labelKembalianJudul.setForeground(Tema.SUKSES_TERANG);
            labelKembalian.setForeground(Tema.SUKSES_TERANG);
            labelKembalian.setText(Ui.rupiah(0));
            return;
        }
        long selisih = bayar - total;
        if (selisih < 0) {
            panelKembalian.setIsi(Tema.MERAH_LEMBUT);
            panelKembalian.setGaris(Tema.MERAH_GARIS);
            labelKembalianJudul.setText("Kurang");
            labelKembalianJudul.setForeground(Tema.BAHAYA);
            labelKembalian.setForeground(Tema.BAHAYA);
            labelKembalian.setText(Ui.rupiah(-selisih));
        } else {
            panelKembalian.setIsi(Tema.HIJAU_LEMBUT);
            panelKembalian.setGaris(Tema.HIJAU_GARIS);
            labelKembalianJudul.setText("Kembalian");
            labelKembalianJudul.setForeground(Tema.SUKSES_TERANG);
            labelKembalian.setForeground(Tema.SUKSES_TERANG);
            labelKembalian.setText(Ui.rupiah(selisih));
        }
        panelKembalian.repaint();
    }

    private void terapkanStatusSesi() {
        if (adaSesi) {
            peringatanSesi.setText(" ");
            tombolBayar.setEnabled(!keranjang.isEmpty());
        } else {
            peringatanSesi.setText("Belum ada sesi kas AKTIF — buka di Tutup Kasir.");
            tombolBayar.setEnabled(false);
        }
    }

    private void bayar() {
        if (!adaSesi) {
            tampilkanPesan("Belum ada sesi kas AKTIF. Buka sesi kas di Tutup Kasir.", true);
            return;
        }
        if (keranjang.isEmpty()) {
            tampilkanPesan("Keranjang masih kosong.", true);
            return;
        }
        long total = totalSekarang();
        Long bayar = Ui.parseRupiah(inputBayar.getText());
        if (bayar == null || bayar < total) {
            tampilkanPesan("Uang bayar kurang dari total belanja.", true);
            return;
        }
        List<PenjualanService.ItemKeranjang> items = new ArrayList<>();
        for (Map.Entry<Long, Integer> e : keranjang.entrySet()) {
            items.add(new PenjualanService.ItemKeranjang(e.getKey(), e.getValue()));
        }
        tombolBayar.setEnabled(false);
        tombolBayar.setText("MEMPROSES…");
        new SwingWorker<PenjualanService.HasilPenjualan, Void>() {
            @Override
            protected PenjualanService.HasilPenjualan doInBackground() {
                return konteks.penjualan().jual(new PenjualanService.PermintaanPenjualan(
                        pengguna.getId(), items, bayar));
            }

            @Override
            protected void done() {
                tombolBayar.setText("BAYAR / SELESAI");
                try {
                    PenjualanService.HasilPenjualan hasil = get();
                    keranjang.clear();
                    inputBayar.setText("");
                    tampilkanPesan("Transaksi " + Ui.nomorTrx(hasil.penjualanId())
                            + " tersimpan · Kembalian " + Ui.rupiah(hasil.kembalian()), false);
                    nomorTrx = hasil.penjualanId() + 1;
                    labelNomor.setText(Ui.nomorTrx(nomorTrx));
                    renderKeranjang();
                    muatUlang();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    tampilkanPesan(pesan(e.getCause()), true);
                    terapkanStatusSesi();
                }
            }
        }.execute();
    }

    private void tampilkanPesan(String teks, boolean galat) {
        pesan.setText(teks == null || teks.isBlank() ? " " : teks);
        pesan.setForeground(galat ? Tema.BAHAYA : Tema.SUKSES_TERANG);
    }

    private static String pesan(Throwable t) {
        return t == null || t.getMessage() == null ? "kesalahan tidak diketahui" : t.getMessage();
    }

    /** Komponen daftar produk dapat diuji tanpa membuka jendela. */
    Component komponenGrid() {
        return panelGrid;
    }
}
