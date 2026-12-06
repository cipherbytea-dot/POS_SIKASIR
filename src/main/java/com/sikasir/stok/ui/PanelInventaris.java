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
    private final TombolBulat tombolSebelum = new TombolBulat("Sebelumnya", null, Tema.PERMUKAAN,
            Tema.TEKS_LEMBUT, Tema.GARIS, 7, 28, 8.75f, 0f);
    private final TombolBulat tombolBerikut = new TombolBulat("Berikutnya", null, Tema.PERMUKAAN,
            Tema.TEKS_LEMBUT, Tema.GARIS, 7, 28, 8.75f, 0f);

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
        add(Ui.gulung(buatIsi()), BorderLayout.CENTER);
    }

    private JPanel buatIsi() {
        JPanel isi = Ui.transparan(null);
        isi.setLayout(new BoxLayout(isi, BoxLayout.Y_AXIS));
        isi.setBorder(BorderFactory.createEmptyBorder(Tema.skala(16), Tema.skala(20),
                Tema.skala(18), Tema.skala(20)));

        TombolBulat opname = new TombolBulat("Stock Opname", Ikon.PAPAN_CENTANG.ikon(14, Tema.TEKS),
                Tema.PERMUKAAN, Tema.TEKS, Tema.GARIS, 8, 32, 10f, 0f);
        opname.addActionListener(e -> navigasi.accept("Stock Opname"));
        TombolBulat tambah = new TombolBulat("Tambah Produk", Ikon.TAMBAH.ikon(14, Color.WHITE),
                Tema.AKSEN, Color.WHITE, null, 8, 32, 10f, 0f);
        tambah.addActionListener(e -> bukaForm(null));
        JPanel aksi = Ui.baris(opname, Box.createHorizontalStrut(Tema.skala(10)), tambah);
        JPanel kepala = Ui.judulLayar("Master data · satuan pcs", "Manajemen Inventori Stok Barang", aksi);
        kepala.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(64)));
        isi.add(kepala);
        isi.add(Ui.jarak(14));

        JPanel deret = Ui.transparan(new GridLayout(1, 4, Tema.skala(14), 0));
        deret.add(kpiSku);
        deret.add(kpiNilai);
        deret.add(kpiMenipis);
        deret.add(kpiHabis);
        deret.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(100)));
        isi.add(deret);
        isi.add(Ui.jarak(14));

        isi.add(buatFilter());
        isi.add(Ui.jarak(12));
        isi.add(buatTabel());
        return isi;
    }

    private JPanel buatFilter() {
        PanelBulat kartu = Ui.kartu(8);
        kartu.setLayout(new BorderLayout());
        kartu.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(56)));

        JPanel kiri = Ui.transparan(null);
        kiri.setLayout(new BoxLayout(kiri, BoxLayout.X_AXIS));
        cari.setPreferredSize(new Dimension(Tema.skala(320), Tema.skala(36)));
        cari.setMaximumSize(new Dimension(Tema.skala(380), Tema.skala(36)));
        kiri.add(cari);
        kiri.add(Box.createHorizontalStrut(Tema.skala(12)));

        panelChip.setOpaque(false);
        panelChip.setLayout(new FlowLayout(FlowLayout.LEFT, Tema.skala(6), 0));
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
        Ui.gayaTabel(tabel, 52);
        tabel.getTableHeader().setPreferredSize(new Dimension(0, Tema.skala(36)));
        String[] kolom = {"Produk & Barcode", "Kategori", "Harga Jual", "HPP Terkini", "Stok (Pcs)",
            "Kedaluwarsa", "Status", "Aksi"};
        model.setKolom(kolom);
        tabel.getColumnModel().getColumn(0).setPreferredWidth(Tema.skala(290));
        tabel.getColumnModel().getColumn(1).setPreferredWidth(Tema.skala(120));
        tabel.getColumnModel().getColumn(2).setPreferredWidth(Tema.skala(100));
        tabel.getColumnModel().getColumn(3).setPreferredWidth(Tema.skala(100));
        tabel.getColumnModel().getColumn(4).setPreferredWidth(Tema.skala(110));
        tabel.getColumnModel().getColumn(5).setPreferredWidth(Tema.skala(120));
        tabel.getColumnModel().getColumn(6).setPreferredWidth(Tema.skala(90));
        tabel.getColumnModel().getColumn(7).setPreferredWidth(Tema.skala(48));
        Ui.rataKananHeader(tabel, 2, 3, 4);
        tabel.getColumnModel().getColumn(0).setCellRenderer(new RendererProduk());
        tabel.getColumnModel().getColumn(1).setCellRenderer(new RendererKategori());
        tabel.getColumnModel().getColumn(2).setCellRenderer(new Ui.RendererAngka());
        tabel.getColumnModel().getColumn(3).setCellRenderer(new Ui.RendererAngka());
        tabel.getColumnModel().getColumn(4).setCellRenderer(new RendererStok());
        tabel.getColumnModel().getColumn(5).setCellRenderer(new Ui.RendererBaris());
        tabel.getColumnModel().getColumn(6).setCellRenderer(new RendererStatus());
        tabel.getColumnModel().getColumn(7).setCellRenderer(new RendererAksi());
        tabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int baris = tabel.rowAtPoint(e.getPoint());
                int kolom = tabel.columnAtPoint(e.getPoint());
                if (baris >= 0 && kolom == 7) {
                    bukaForm(model.produkDi(baris));
                }
            }
        });

        JScrollPane scroll = new JScrollPane(tabel);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Tema.PERMUKAAN);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        kartu.add(scroll, BorderLayout.CENTER);
        kartu.add(buatKaki(), BorderLayout.SOUTH);
        kartu.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(502)));
        kartu.setPreferredSize(new Dimension(0, Tema.skala(498)));
        return kartu;
    }

    private JPanel buatKaki() {
        JPanel kaki = Ui.transparan(new BorderLayout());
        kaki.setBorder(BorderFactory.createEmptyBorder(Tema.skala(8), Tema.skala(14),
                Tema.skala(9), Tema.skala(14)));
        JPanel kiri = Ui.baris(infoJumlah);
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
            kotak.setPreferredSize(new Dimension(Tema.skala(28), Tema.skala(28)));
            kotak.setMaximumSize(new Dimension(Tema.skala(28), Tema.skala(28)));
            kotak.setMinimumSize(new Dimension(Tema.skala(28), Tema.skala(28)));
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
            {"kedaluwarsa", "Kedaluwarsa ≤ 14 hr"}};
        for (String[] o : opsi) {
            ChipKategori chip = new ChipKategori(o[1], null);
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
                    String batas = LocalDate.now().plusDays(14).toString();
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
                            + " dari " + produk.size() + " produk aktif · Per halaman: " + PER_HALAMAN);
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
            JLabel nama = Ui.label(p.getNama(), true, 9.5f, Tema.TEKS);
            String barcode = p.getBarcode() == null || p.getBarcode().isBlank() ? "—" : p.getBarcode();
            JLabel kode = Ui.label(barcode, false, 8.25f, Tema.TEKS_REDUP);
            JPanel isi = Ui.transparan(null);
            isi.setLayout(new BoxLayout(isi, BoxLayout.Y_AXIS));
            isi.add(nama);
            isi.add(kode);
            panel.add(isi, BorderLayout.CENTER);
            if (dipilih) {
                panel.setOpaque(true);
                panel.setBackground(Tema.BIRU_LEMBUT);
            }
            panel.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.GARIS_TABEL),
                    BorderFactory.createEmptyBorder(0, Tema.skala(14), 0, Tema.skala(8))));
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
            JLabel label = Ui.label(nama, false, 9.5f, Tema.TEKS);
            label.setIcon(KartuKPI.titik(warna, 7));
            label.setIconTextGap(Tema.skala(6));
            label.setOpaque(true);
            label.setBackground(dipilih ? Tema.BIRU_LEMBUT : Tema.PERMUKAAN);
            label.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.GARIS_TABEL),
                    BorderFactory.createEmptyBorder(0, Tema.skala(14), 0, Tema.skala(8))));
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
            JLabel satuan = Ui.label(rincian.toString(), false, 8f, Tema.TEKS_REDUP);
            JPanel isi = Ui.transparan(null);
            isi.setLayout(new BoxLayout(isi, BoxLayout.Y_AXIS));
            isi.add(angka);
            isi.add(satuan);
            panel.add(isi, BorderLayout.CENTER);
            if (dipilih) {
                panel.setOpaque(true);
                panel.setBackground(Tema.BIRU_LEMBUT);
            }
            panel.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.GARIS_TABEL),
                    BorderFactory.createEmptyBorder(0, Tema.skala(14), 0, Tema.skala(8))));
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
            Chip chip = new Chip(teks, ikon, isi, warna, garis, warna, 22, 8.5f, 8, 4);
            JPanel deret = Ui.transparan(null);
            deret.setLayout(new BoxLayout(deret, BoxLayout.X_AXIS));
            deret.add(chip);
            deret.add(Box.createHorizontalGlue());
            JPanel panel = Ui.transparan(new BorderLayout());
            panel.add(deret, BorderLayout.CENTER);
            if (dipilih) {
                panel.setOpaque(true);
                panel.setBackground(Tema.BIRU_LEMBUT);
            }
            panel.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.GARIS_TABEL),
                    BorderFactory.createEmptyBorder(0, Tema.skala(14), 0, Tema.skala(8))));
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
