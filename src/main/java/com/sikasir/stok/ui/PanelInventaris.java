package com.sikasir.stok.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;

import com.sikasir.stok.KonteksAplikasi;
import com.sikasir.stok.model.Kategori;
import com.sikasir.stok.model.Produk;
import com.sikasir.stok.model.User;
import com.sikasir.stok.service.LaporanService;

/** L04 Master Data / Manajemen Inventori: KPI, pencarian, filter, tabel produk, form CRUD. */
public class PanelInventaris extends JPanel implements Layar {

    private static final int PER_HALAMAN = 8;

    private final KonteksAplikasi konteks;
    private final User pengguna;
    private final Consumer<String> navigasi;

    private final KartuKPI kpiSku = new KartuKPI("Total SKU Aktif", Ikon.KOTAK, Tema.AKSEN,
            Tema.PERMUKAAN, Tema.GARIS_KARTU, Tema.TEKS);
    private final KartuKPI kpiNilai = new KartuKPI("Nilai Persediaan (HPP)", Ikon.GRAFIK, Tema.AKSEN,
            Tema.PERMUKAAN, Tema.GARIS_KARTU, Tema.TEKS);
    private final KartuKPI kpiMenipis = new KartuKPI("Stok Menipis", Ikon.PERINGATAN, Tema.KUNING,
            Tema.KUNING_LEMBUT, Tema.KUNING_GARIS, Tema.KUNING);
    private final KartuKPI kpiHabis = new KartuKPI("Stok Habis & Expired", Ikon.SERU, Tema.BAHAYA,
            Tema.MERAH_LEMBUT, Tema.MERAH_GARIS, Tema.BAHAYA);

    private final KolomCari cari = new KolomCari("Cari nama produk atau barcode…", teks -> {
        kataCari = teks == null ? "" : teks.trim().toLowerCase();
        halaman = 0;
        muatTabel();
    });
    private final JPanel panelChip = Ui.transparan(new FlowLayout(FlowLayout.LEFT, Tema.skala(6), 0));
    private final JComboBox<String> comboKategori = new JComboBox<>();
    private final ModelProduk model = new ModelProduk();
    private final JTable tabel = new JTable(model);
    private final JLabel infoJumlah = Ui.label("Menampilkan 0 produk", false, 8.75f, Tema.TEKS_REDUP);
    private final JPanel deretHalaman = Ui.transparan(null);
    private final TombolBulat tombolSebelum = new TombolBulat("‹  Sebelumnya", null, Tema.ABU_LEMBUT,
            Tema.TEKS_REDUP, null, 7, 25, 8.75f, 0f);
    private final TombolBulat tombolBerikut = new TombolBulat("Berikutnya  ›", null, Tema.PERMUKAAN,
            Tema.TEKS, Tema.GARIS, 7, 25, 8.75f, 0f);

    private String kataCari = "";
    private String filter = "semua";
    private Long kategoriId;
    private int halaman;
    private int versiTabel;
    private boolean mengisiCombo;
    private List<Produk> produk = List.of();
    private final Map<Long, Kategori> kategoriPerId = new LinkedHashMap<>();
    private LaporanService.RingkasanInventaris ringkasan;
    private boolean sedangMemuat;

    public PanelInventaris(KonteksAplikasi konteks, User pengguna, Consumer<String> navigasi) {
        this.konteks = konteks;
        this.pengguna = pengguna;
        this.navigasi = navigasi;
        setOpaque(false);
        setLayout(new BorderLayout());
        add(Ui.gulung(Ui.bungkusAtas(buatIsi())), BorderLayout.CENTER);
    }

    private JPanel buatIsi() {
        JPanel isi = Ui.transparan(null);
        isi.setLayout(new BoxLayout(isi, BoxLayout.Y_AXIS));
        isi.setBorder(BorderFactory.createEmptyBorder(Tema.skala(16), Tema.skala(20),
                Tema.skala(18), Tema.skala(14)));

        TombolBulat opname = new TombolBulat("Stock Opname", Ikon.PAPAN_CENTANG.ikon(14, Tema.TEKS),
                Tema.PERMUKAAN, Tema.TEKS, Tema.GARIS, 10, 32, 10.5f, 0f);
        opname.addActionListener(e -> navigasi.accept("Stock Opname"));
        // Rubrik #2: Supplier & Kategori punya layar CRUD+cari sendiri, dijangkau dari sini.
        TombolBulat kategori = new TombolBulat("Kategori", Ikon.KOTAK.ikon(14, Tema.TEKS),
                Tema.PERMUKAAN, Tema.TEKS, Tema.GARIS, 10, 32, 10.5f, 0f);
        kategori.addActionListener(e -> navigasi.accept("Kategori"));
        TombolBulat supplier = new TombolBulat("Supplier", Ikon.TRUK.ikon(14, Tema.TEKS),
                Tema.PERMUKAAN, Tema.TEKS, Tema.GARIS, 10, 32, 10.5f, 0f);
        supplier.addActionListener(e -> navigasi.accept("Supplier"));
        TombolBulat tambah = new TombolBulat("Tambah Produk", Ikon.TAMBAH.ikon(14, Color.WHITE),
                Tema.AKSEN, Color.WHITE, null, 10, 32, 10.5f, 0f);
        // Tombol utama pada foto lebih lapang daripada tombol sekunder.
        tambah.setPreferredSize(new Dimension(tambah.getPreferredSize().width + Tema.skala(18),
                tambah.getPreferredSize().height));
        tambah.setMaximumSize(tambah.getPreferredSize());
        tambah.addActionListener(e -> bukaForm(null));
        JPanel aksi = Ui.baris(kategori, Box.createHorizontalStrut(Tema.skala(8)), supplier,
                Box.createHorizontalStrut(Tema.skala(8)), opname,
                Box.createHorizontalStrut(Tema.skala(10)), tambah);
        JPanel kepala = Ui.judulLayar("Master data · satuan pcs", "Manajemen Inventori Stok Barang", aksi);
        kepala.setPreferredSize(new Dimension(Tema.skala(100), Tema.skala(40)));
        kepala.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(64)));
        isi.add(kepala);
        isi.add(Ui.jarak(17));
        kpiSku.aturJarakAtas(20);
        kpiNilai.aturJarakAtas(20);
        kpiMenipis.aturJarakAtas(20);
        kpiHabis.aturJarakAtas(20);
        kpiSku.aturJarakKeterangan(2);
        kpiNilai.aturJarakKeterangan(2);
        kpiMenipis.aturJarakKeterangan(2);
        kpiHabis.aturJarakKeterangan(2);

        JPanel deret = Ui.transparan(new GridLayout(1, 4, Tema.skala(14), 0));
        deret.add(kpiSku);
        deret.add(kpiNilai);
        deret.add(kpiMenipis);
        deret.add(kpiHabis);
        deret.setPreferredSize(new Dimension(Tema.skala(1000), Tema.skala(102)));
        deret.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(102)));
        isi.add(deret);
        isi.add(Ui.jarak(20));

        isi.add(buatFilter());
        isi.add(Ui.jarak(19));
        isi.add(buatTabel());
        return isi;
    }

    private JPanel buatFilter() {
        PanelBulat kartu = Ui.kartu(8);
        kartu.setLayout(new BorderLayout());
        kartu.setPreferredSize(new Dimension(Tema.skala(1000), Tema.skala(60)));
        kartu.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(60)));

        JPanel kiri = Ui.transparan(null);
        kiri.setLayout(new BoxLayout(kiri, BoxLayout.X_AXIS));
        cari.setPreferredSize(new Dimension(Tema.skala(348), Tema.skala(36)));
        cari.setMaximumSize(new Dimension(Tema.skala(348), Tema.skala(36)));
        kiri.add(Box.createHorizontalStrut(Tema.skala(5)));
        kiri.add(cari);
        kiri.add(Box.createHorizontalStrut(Tema.skala(6)));

        panelChip.setOpaque(false);
        // BoxLayout X memusatkan chip secara vertikal terhadap kolom pencarian (foto).
        panelChip.setLayout(new BoxLayout(panelChip, BoxLayout.X_AXIS));
        kiri.add(panelChip);

        JPanel kanan = Ui.transparan(null);
        kanan.setLayout(new BoxLayout(kanan, BoxLayout.X_AXIS));
        kanan.add(Ui.label("Kategori:", false, 9f, Tema.TEKS_REDUP));
        kanan.add(Box.createHorizontalStrut(Tema.skala(7)));
        comboKategori.setFont(Tema.huruf(Font.PLAIN, 9.5f));
        comboKategori.setPreferredSize(new Dimension(Tema.skala(150), Tema.skala(32)));
        comboKategori.setMaximumSize(new Dimension(Tema.skala(170), Tema.skala(32)));
        comboKategori.addActionListener(e -> {
            if (mengisiCombo) {
                return;
            }
            int pilih = comboKategori.getSelectedIndex();
            if (pilih <= 0) {
                kategoriId = null;
            } else {
                List<Kategori> daftar = new ArrayList<>(kategoriPerId.values());
                kategoriId = pilih - 1 < daftar.size() ? daftar.get(pilih - 1).getId() : null;
            }
            halaman = 0;
            muatTabel();
        });
        kanan.add(comboKategori);

        JPanel kiriBungkus = Ui.transparan(new BorderLayout());
        kiriBungkus.add(kiri, BorderLayout.WEST);
        kartu.add(kiriBungkus, BorderLayout.CENTER);
        kartu.add(kanan, BorderLayout.EAST);
        return kartu;
    }

    private JPanel buatTabel() {
        PanelBulat kartu = new PanelBulat(12, Tema.PERMUKAAN, Tema.GARIS_KARTU);
        kartu.setLayout(new BorderLayout());
        Ui.gayaTabel(tabel, 41);
        tabel.setFont(Tema.huruf(Font.PLAIN, 10.5f));
        tabel.getTableHeader().setPreferredSize(new Dimension(0, Tema.skala(40)));
        tabel.getTableHeader().setBackground(Tema.PERMUKAAN_LEMBUT);
        String[] kolom = {"Produk & Barcode", "Kategori", "Harga Jual", "HPP Terkini", "Stok (Pcs)",
            "Kedaluwarsa", "Status", "Aksi"};
        model.setKolom(kolom);
        // Lebar kolom mengikuti posisi teks pada foto (padding sel 6 px, bukan 14).
        int[] lebar = {309, 160, 98, 129, 216, 144, 186, 33};
        for (int i = 0; i < lebar.length; i++) {
            tabel.getColumnModel().getColumn(i).setPreferredWidth(Tema.skala(lebar[i]));
        }
        tabel.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        Ui.RendererHeader headerKiri = new Ui.RendererHeader(SwingConstants.LEFT, 6, 6, 10.25f,
                Tema.PERMUKAAN_LEMBUT);
        for (int k : new int[]{0, 1, 5, 6, 7}) {
            tabel.getColumnModel().getColumn(k).setHeaderRenderer(headerKiri);
        }
        Ui.RendererHeader headerKanan = new Ui.RendererHeader(SwingConstants.RIGHT, 6, 8, 10.25f,
                Tema.PERMUKAAN_LEMBUT);
        for (int k : new int[]{2, 3, 4}) {
            tabel.getColumnModel().getColumn(k).setHeaderRenderer(headerKanan);
        }
        tabel.getColumnModel().getColumn(0).setCellRenderer(new RendererProduk());
        tabel.getColumnModel().getColumn(1).setCellRenderer(new RendererKategori());
        tabel.getColumnModel().getColumn(2).setCellRenderer(new Ui.RendererAngka(6, 8, 10.5f));
        tabel.getColumnModel().getColumn(3).setCellRenderer(new Ui.RendererAngka(6, 8, 10.5f));
        tabel.getColumnModel().getColumn(4).setCellRenderer(new RendererStok());
        tabel.getColumnModel().getColumn(5).setCellRenderer(new Ui.RendererBaris(6, 8));
        tabel.getColumnModel().getColumn(6).setCellRenderer(new RendererStatus());
        tabel.getColumnModel().getColumn(7).setCellRenderer(new RendererAksi());
        tabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                tampilkanPopover(e);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                tampilkanPopover(e);
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                int baris = tabel.rowAtPoint(e.getPoint());
                if (baris < 0) {
                    return;
                }
                int kolom = tabel.columnAtPoint(e.getPoint());
                if (kolom == 7 || e.getClickCount() == 2) {
                    bukaForm(model.produkDi(baris));
                }
            }

            private void tampilkanPopover(MouseEvent e) {
                if (!e.isPopupTrigger()) {
                    return;
                }
                int baris = tabel.rowAtPoint(e.getPoint());
                if (baris < 0) {
                    return;
                }
                tabel.setRowSelectionInterval(baris, baris);
                popoverProduk(model.produkDi(baris)).show(tabel, e.getX(), e.getY());
            }
        });

        JScrollPane scroll = new JScrollPane(tabel);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Tema.PERMUKAAN);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        kartu.add(scroll, BorderLayout.CENTER);
        kartu.add(buatKaki(), BorderLayout.SOUTH);
        kartu.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(406)));
        kartu.setPreferredSize(new Dimension(0, Tema.skala(406)));
        return kartu;
    }

    private JPanel buatKaki() {
        JPanel kaki = Ui.panelBawahBulat(12, Tema.PERMUKAAN_LEMBUT);
        kaki.setLayout(new BorderLayout());
        kaki.setBorder(BorderFactory.createEmptyBorder(Tema.skala(6), Tema.skala(14),
                Tema.skala(6), Tema.skala(18)));
        JComboBox<String> perHalaman = new JComboBox<>(new String[]{"8"});
        perHalaman.setFont(Tema.huruf(Font.PLAIN, 9.5f));
        perHalaman.setBackground(Tema.PERMUKAAN);
        perHalaman.setPreferredSize(new Dimension(Tema.skala(46), Tema.skala(26)));
        perHalaman.setMaximumSize(new Dimension(Tema.skala(46), Tema.skala(26)));
        JPanel kiri = Ui.transparan(null);
        kiri.setLayout(new BoxLayout(kiri, BoxLayout.X_AXIS));
        kiri.add(infoJumlah);
        kiri.add(Box.createHorizontalStrut(Tema.skala(18)));
        kiri.add(Ui.label("Per halaman:", false, 8.75f, Tema.TEKS_REDUP));
        kiri.add(Box.createHorizontalStrut(Tema.skala(7)));
        kiri.add(perHalaman);
        JPanel kanan = Ui.transparan(null);
        kanan.setLayout(new BoxLayout(kanan, BoxLayout.X_AXIS));
        tombolSebelum.addActionListener(e -> {
            if (halaman > 0) {
                halaman--;
                muatTabel();
            }
        });
        tombolBerikut.addActionListener(e -> {
            int totalHalaman = totalHalaman();
            if (halaman + 1 < totalHalaman) {
                halaman++;
                muatTabel();
            }
        });
        deretHalaman.setOpaque(false);
        deretHalaman.setLayout(new BoxLayout(deretHalaman, BoxLayout.X_AXIS));
        kanan.add(tombolSebelum);
        kanan.add(Box.createHorizontalStrut(Tema.skala(6)));
        kanan.add(deretHalaman);
        kanan.add(Box.createHorizontalStrut(Tema.skala(6)));
        kanan.add(tombolBerikut);
        kaki.add(kiri, BorderLayout.WEST);
        kaki.add(kanan, BorderLayout.EAST);
        return kaki;
    }

    /** Tombol nomor halaman persis foto: halaman aktif biru, halaman lain putih bergaris. */
    private void renderHalaman() {
        deretHalaman.removeAll();
        int total = totalHalaman();
        for (int i = 0; i < total; i++) {
            boolean aktif = i == halaman;
            PanelBulat kotak = new PanelBulat(7, aktif ? Tema.AKSEN : Tema.PERMUKAAN,
                    aktif ? null : Tema.GARIS);
            kotak.setLayout(new BorderLayout());
            kotak.setPreferredSize(new Dimension(Tema.skala(25), Tema.skala(25)));
            kotak.setMaximumSize(new Dimension(Tema.skala(25), Tema.skala(25)));
            kotak.setMinimumSize(new Dimension(Tema.skala(25), Tema.skala(25)));
            JLabel angka = Ui.label(String.valueOf(i + 1), aktif, 9f,
                    aktif ? Color.WHITE : Tema.TEKS_LEMBUT);
            angka.setHorizontalAlignment(SwingConstants.CENTER);
            kotak.add(angka, BorderLayout.CENTER);
            if (!aktif) {
                final int tujuan = i;
                kotak.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                kotak.addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseClicked(MouseEvent e) {
                        halaman = tujuan;
                        muatTabel();
                    }
                });
            }
            deretHalaman.add(kotak);
            if (i < total - 1) {
                deretHalaman.add(Box.createHorizontalStrut(Tema.skala(6)));
            }
        }
        deretHalaman.revalidate();
        deretHalaman.repaint();
    }

    private int totalHalaman() {
        int total = (int) Math.ceil(produk.size() / (double) PER_HALAMAN);
        return Math.max(1, total);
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
                LaporanService.RingkasanInventaris inv = konteks.laporan().ringkasanInventaris(14);
                return new Data(kategori, inv);
            }

            @Override
            protected void done() {
                sedangMemuat = false;
                try {
                    Data data = get();
                    kategoriPerId.clear();
                    for (Kategori k : data.kategori()) {
                        kategoriPerId.put(k.getId(), k);
                    }
                    ringkasan = data.inventaris();
                    terapkanKpi();
                    isiComboKategori();
                    renderChip();
                    muatTabel();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    infoJumlah.setText("Gagal memuat inventaris: " + pesan(e.getCause()));
                }
            }
        }.execute();
    }

    private record Data(List<Kategori> kategori, LaporanService.RingkasanInventaris inventaris) {
    }

    private void terapkanKpi() {
        if (ringkasan == null) {
            return;
        }
        kpiSku.setNilai(ringkasan.skuAktif() + " SKU", ringkasan.totalPcs() + " total pcs tersedia");
        kpiNilai.setNilai(Ui.rupiah(ringkasan.valuasi()), "Moving Average terkini");
        kpiMenipis.setNilai(ringkasan.menipis() + " Produk", "Di bawah batas minimum");
        int kedaluwarsa = ringkasan.dekatKedaluwarsa();
        kpiHabis.setNilai(ringkasan.habis() + " Habis · " + kedaluwarsa + " Dekat",
                "Perlu restok segera");
    }

    private void isiComboKategori() {
        mengisiCombo = true;
        comboKategori.removeAllItems();
        comboKategori.addItem("Semua Kategori");
        for (Kategori k : kategoriPerId.values()) {
            comboKategori.addItem(k.getNama());
        }
        mengisiCombo = false;
    }

    private void renderChip() {
        panelChip.removeAll();
        String[][] opsi = {{"semua", "Semua"}, {"menipis", "Menipis / Habis"},
            {"kedaluwarsa", "Kedaluwarsa maks. 14 hr"}};
        boolean pertama = true;
        for (String[] o : opsi) {
            if (!pertama) {
                panelChip.add(Box.createHorizontalStrut(Tema.skala(4)));
            }
            pertama = false;
            ChipKategori chip = new ChipKategori(o[1], null);
            chip.setUkuran(23, 10f, 13, 13);
            chip.setAktif(filter.equals(o[0]));
            chip.addActionListener(e -> {
                filter = o[0];
                halaman = 0;
                renderChip();
                muatTabel();
            });
            panelChip.add(chip);
        }
        panelChip.revalidate();
        panelChip.repaint();
    }

    /** Ambil ulang daftar produk lalu saring/potong di EDT; data master kecil (±12 baris). */
    private void muatTabel() {
        int versi = ++versiTabel;
        new SwingWorker<List<Produk>, Void>() {
            @Override
            protected List<Produk> doInBackground() {
                return konteks.master().cariProdukAktif(null, null, Integer.MAX_VALUE, 0);
            }

            @Override
            protected void done() {
                if (versi != versiTabel) {
                    return;
                }
                try {
                    List<Produk> semua = get();
                    List<Produk> saring = new ArrayList<>();
                    String batas = com.sikasir.stok.util.TanggalWaktu.tanggalSekarang().plusDays(14).toString();
                    for (Produk p : semua) {
                        if (kategoriId != null && p.getKategoriId() != kategoriId) {
                            continue;
                        }
                        if (!kataCari.isEmpty()) {
                            String nama = p.getNama() == null ? "" : p.getNama().toLowerCase();
                            String barcode = p.getBarcode() == null ? "" : p.getBarcode().toLowerCase();
                            if (!nama.contains(kataCari) && !barcode.contains(kataCari)) {
                                continue;
                            }
                        }
                        boolean menipis = p.getStokPcs() <= p.getStokMinimum();
                        boolean kedaluwarsa = p.getTanggalExpired() != null
                                && p.getTanggalExpired().compareTo(batas) <= 0;
                        if ("menipis".equals(filter) && !menipis) {
                            continue;
                        }
                        if ("kedaluwarsa".equals(filter) && !kedaluwarsa) {
                            continue;
                        }
                        saring.add(p);
                    }
                    produk = saring;
                    int maksHalaman = totalHalaman();
                    if (halaman >= maksHalaman) {
                        halaman = maksHalaman - 1;
                    }
                    if (halaman < 0) {
                        halaman = 0;
                    }
                    int dari = halaman * PER_HALAMAN;
                    int sampai = Math.min(produk.size(), dari + PER_HALAMAN);
                    model.setData(produk.subList(dari, sampai));
                    infoJumlah.setText("Menampilkan " + (produk.isEmpty() ? 0 : dari + 1) + "–" + sampai
                            + " dari " + produk.size() + " produk aktif");
                    renderHalaman();
                    tombolSebelum.setEnabled(halaman > 0);
                    tombolBerikut.setEnabled(halaman + 1 < totalHalaman());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    infoJumlah.setText("Gagal memuat produk: " + pesan(e.getCause()));
                }
            }
        }.execute();
    }

    /** Popover aksi baris produk (foto Interaksi Kecil): harga, opname, kedaluwarsa, arsip. */
    private BarisPopoverAksi popoverProduk(Produk p) {
        BarisPopoverAksi popover = new BarisPopoverAksi();
        popover.tambah("Ubah Harga & Rasio Dus", Ikon.PENSIL, null, () -> bukaForm(p));
        popover.tambah("Stock Opname Cepat", Ikon.PAPAN_CENTANG, null,
                () -> navigasi.accept("Stock Opname"));
        popover.tambah("Perbarui Tanggal Kedaluwarsa", Ikon.KALENDER, null, () -> bukaForm(p));
        popover.tambah("Nonaktifkan Produk (Arsip)", Ikon.HAPUS, Tema.BAHAYA,
                () -> konfirmasiArsip(p));
        return popover;
    }

    /** Nonaktifkan produk tanpa menghapus riwayatnya (PLAN §4.3: dilarang hard-delete). */
    private void konfirmasiArsip(Produk p) {
        int jawab = javax.swing.JOptionPane.showConfirmDialog(this,
                "Nonaktifkan \"" + p.getNama() + "\"?\nRiwayat transaksi tetap tersimpan.",
                "Nonaktifkan Produk", javax.swing.JOptionPane.YES_NO_OPTION,
                javax.swing.JOptionPane.WARNING_MESSAGE);
        if (jawab != javax.swing.JOptionPane.YES_OPTION) {
            return;
        }
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                konteks.master().setProdukAktif(pengguna.getId(), p.getId(), false);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    Toast.sukses(PanelInventaris.this,
                            "Produk " + p.getNama() + " dinonaktifkan (arsip).");
                    muatUlang();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    Toast.galat(PanelInventaris.this, pesan(e.getCause()));
                }
            }
        }.execute();
    }

    private void bukaForm(Produk p) {
        DialogProduk dialog = new DialogProduk(this, konteks, pengguna, p,
                new ArrayList<>(kategoriPerId.values()), this::muatUlang);
        dialog.setVisible(true);
    }

    private static String pesan(Throwable t) {
        return t == null || t.getMessage() == null ? "kesalahan tidak diketahui" : t.getMessage();
    }

    private static final class ModelProduk extends AbstractTableModel {
        private String[] kolom = {"Produk & Barcode", "Kategori", "Harga Jual", "HPP Terkini",
            "Stok (Pcs)", "Kedaluwarsa", "Status", "Aksi"};
        private List<Produk> data = List.of();

        void setKolom(String[] kolom) {
            this.kolom = kolom;
        }

        void setData(List<Produk> dataBaru) {
            data = dataBaru;
            fireTableDataChanged();
        }

        Produk produkDi(int baris) {
            return baris >= 0 && baris < data.size() ? data.get(baris) : null;
        }

        @Override
        public int getRowCount() {
            return data.size();
        }

        @Override
        public int getColumnCount() {
            return kolom.length;
        }

        @Override
        public String getColumnName(int kolom) {
            return this.kolom[kolom];
        }

        @Override
        public Object getValueAt(int baris, int kolom) {
            Produk p = data.get(baris);
            return switch (kolom) {
                case 0 -> p;
                case 1 -> p.getKategoriId();
                case 2 -> Ui.rupiah(p.getHargaJual());
                case 3 -> Ui.rupiah(p.getHppTerkini());
                case 4 -> p.getStokPcs();
                case 5 -> p.getTanggalExpired() == null ? "—" : p.getTanggalExpired();
                case 6 -> p;
                case 7 -> "Ubah";
                default -> "";
            };
        }

        @Override
        public boolean isCellEditable(int baris, int kolom) {
            return false;
        }
    }

    private final class RendererProduk extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable tabel, Object nilai, boolean dipilih,
                                                       boolean fokus, int baris, int kolom) {
            Produk p = (Produk) nilai;
            JPanel panel = Ui.transparan(new BorderLayout());
            JLabel nama = Ui.label(p.getNama(), true, 10.75f, Tema.TEKS);
            String barcode = p.getBarcode() == null || p.getBarcode().isBlank() ? "—" : p.getBarcode();
            JLabel kode = Ui.label(barcode, false, 9.5f, Tema.TEKS_REDUP);
            JPanel isi = Ui.transparan(null);
            isi.setLayout(new BoxLayout(isi, BoxLayout.Y_AXIS));
            // Blok dua baris dipusatkan vertikal seperti foto (BoxLayout tidak memusatkan sendiri).
            isi.add(Box.createVerticalGlue());
            isi.add(nama);
            isi.add(kode);
            isi.add(Box.createVerticalGlue());
            panel.add(isi, BorderLayout.CENTER);
            if (dipilih) {
                panel.setOpaque(true);
                panel.setBackground(Tema.BIRU_LEMBUT);
            }
            panel.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.GARIS_TABEL),
                    BorderFactory.createEmptyBorder(0, Tema.skala(6), 0, Tema.skala(8))));
            return panel;
        }
    }

    private final class RendererKategori extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable tabel, Object nilai, boolean dipilih,
                                                       boolean fokus, int baris, int kolom) {
            Kategori k = nilai == null ? null : kategoriPerId.get((Long) nilai);
            Color warna = k == null ? Tema.TEKS_REDUP : Ui.dariHex(k.getWarnaHex(), Tema.TEKS_REDUP);
            String nama = k == null ? "Tanpa kategori" : k.getNama();
            JLabel label = Ui.label(nama, false, 10.5f, Tema.TEKS);
            label.setIcon(KartuKPI.titik(warna, 8));
            label.setIconTextGap(Tema.skala(4));
            label.setOpaque(true);
            label.setBackground(dipilih ? Tema.BIRU_LEMBUT : Tema.PERMUKAAN);
            label.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.GARIS_TABEL),
                    BorderFactory.createEmptyBorder(0, Tema.skala(4), 0, Tema.skala(8))));
            return label;
        }
    }

    private final class RendererStok extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable tabel, Object nilai, boolean dipilih,
                                                       boolean fokus, int baris, int kolom) {
            int stok = (int) nilai;
            Produk p = model.produkDi(baris);
            JPanel panel = Ui.transparan(new BorderLayout());
            JLabel angka = Ui.label(stok + " pcs", true, 10.5f, Tema.TEKS);
            StringBuilder rincian = new StringBuilder();
            if (p != null && p.getRasioKonversi() != null && p.getRasioKonversi() > 1) {
                rincian.append("1 dus = ").append(p.getRasioKonversi()).append(" pcs · ");
            }
            rincian.append("min ").append(p == null ? 0 : p.getStokMinimum());
            JLabel satuan = Ui.label(rincian.toString(), false, 9f, Tema.TEKS_REDUP);
            JPanel isi = Ui.transparan(null);
            isi.setLayout(new BoxLayout(isi, BoxLayout.Y_AXIS));
            angka.setAlignmentX(Component.RIGHT_ALIGNMENT);
            satuan.setAlignmentX(Component.RIGHT_ALIGNMENT);
            isi.add(Box.createVerticalGlue());
            isi.add(angka);
            isi.add(satuan);
            isi.add(Box.createVerticalGlue());
            JPanel rataKanan = Ui.transparan(new BorderLayout());
            rataKanan.add(isi, BorderLayout.EAST);
            panel.add(rataKanan, BorderLayout.CENTER);
            if (dipilih) {
                panel.setOpaque(true);
                panel.setBackground(Tema.BIRU_LEMBUT);
            }
            panel.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.GARIS_TABEL),
                    BorderFactory.createEmptyBorder(0, Tema.skala(6), 0, Tema.skala(8))));
            return panel;
        }
    }

    private static final class RendererStatus extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable tabel, Object nilai, boolean dipilih,
                                                       boolean fokus, int baris, int kolom) {
            Produk p = (Produk) nilai;
            String teks;
            Ikon ikon;
            Color isi;
            Color warna;
            Color garis;
            if (p.getStokPcs() == 0) {
                teks = "Habis";
                ikon = Ikon.SERU;
                isi = Tema.MERAH_LEMBUT;
                warna = Tema.BAHAYA;
                garis = Tema.MERAH_GARIS;
            } else if (p.getStokPcs() <= p.getStokMinimum()) {
                teks = "Menipis";
                ikon = Ikon.PERINGATAN;
                isi = Tema.KUNING_LEMBUT;
                warna = Tema.KUNING;
                garis = Tema.KUNING_GARIS;
            } else {
                teks = "Normal";
                ikon = Ikon.CENTANG;
                isi = Tema.HIJAU_LEMBUT;
                warna = Tema.SUKSES_TERANG;
                garis = Tema.HIJAU_GARIS;
            }
            Chip chip = new Chip(teks, ikon, isi, warna, garis, warna, 19, 9f, 7, 4);
            JPanel panel = Ui.transparan(new GridBagLayout());
            // Sel melebar penuh; chip menempel kiri dan dipusatkan vertikal seperti foto.
            java.awt.GridBagConstraints kendala = new java.awt.GridBagConstraints();
            kendala.gridx = 0;
            kendala.weightx = 1;
            kendala.weighty = 1;
            kendala.anchor = java.awt.GridBagConstraints.WEST;
            panel.add(chip, kendala);
            if (dipilih) {
                panel.setOpaque(true);
                panel.setBackground(Tema.BIRU_LEMBUT);
            }
            panel.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.GARIS_TABEL),
                    BorderFactory.createEmptyBorder(0, Tema.skala(6), 0, Tema.skala(8))));
            return panel;
        }
    }

    private static final class RendererAksi extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable tabel, Object nilai, boolean dipilih,
                                                       boolean fokus, int baris, int kolom) {
            JLabel label = new JLabel(Ikon.PENSIL.ikon(14, Tema.TEKS_LEMBUT));
            label.setHorizontalAlignment(SwingConstants.CENTER);
            label.setOpaque(true);
            label.setBackground(dipilih ? Tema.BIRU_LEMBUT : Tema.PERMUKAAN);
            label.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            label.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.GARIS_TABEL));
            return label;
        }
    }
}
