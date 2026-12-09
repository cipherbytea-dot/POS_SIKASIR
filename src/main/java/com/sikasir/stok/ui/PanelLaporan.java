package com.sikasir.stok.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutionException;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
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
import com.sikasir.stok.util.Csv;
import com.sikasir.stok.util.TanggalWaktu;

/**
 * L09 Laporan Pemilik: tiga tab (Rekap Pembelian, Stok &amp; Kedaluwarsa, Rekonsiliasi Kas).
 *
 * <p>Tab, KPI, tabel, dan paginasi mengikuti tiga foto acuan. Angka dihitung dari service
 * laporan yang sama dengan Dashboard Pemilik sehingga konsisten antar layar.
 */
public class PanelLaporan extends JPanel implements Layar {

    private static final Locale LOCALE_ID = Locale.forLanguageTag("id-ID");
    private static final DateTimeFormatter TANGGAL_PENDEK =
            DateTimeFormatter.ofPattern("dd MMM yyyy", LOCALE_ID);
    private static final DateTimeFormatter TANGGAL_TANPA_TAHUN =
            DateTimeFormatter.ofPattern("dd MMM", LOCALE_ID);
    private static final int PER_HALAMAN = 5;

    private static final String TAB_REKAP = "Rekap Pembelian";
    private static final String TAB_STOK = "Stok & Kedaluwarsa";
    private static final String TAB_REKONSILIASI = "Rekonsiliasi Kas";

    private final KonteksAplikasi konteks;
    private final User pengguna;

    private final JLabel kicker = Ui.kicker("", Tema.TEKS_REDUP);
    private final JLabel judul = Ui.label("", true, 18.75f, Tema.TEKS);
    private final JPanel barisTab = Ui.transparan(null);
    private final Map<String, TabView> daftarTab = new HashMap<>();
    private final CardLayout kartu = new CardLayout();
    private final JPanel isiTab = new JPanel(kartu);
    private String tabAktif = TAB_REKONSILIASI;

    private LaporanService.RekapPembelian rekap = new LaporanService.RekapPembelian(List.of(), 0, 0, 0);
    private List<Produk> produk = List.of();
    private Map<Long, String> namaKategori = Map.of();
    private LaporanService.RingkasanInventaris inventaris =
            new LaporanService.RingkasanInventaris(0, 0, 0, 0, 0, 0);
    private List<LaporanService.RingkasanSesi> sesi = List.of();
    private boolean sedangMemuat;

    public PanelLaporan(KonteksAplikasi konteks, User pengguna) {
        this.konteks = konteks;
        this.pengguna = pengguna;
        setOpaque(false);
        setLayout(new BorderLayout());
        isiTab.setOpaque(false);
        daftarTab.put(TAB_REKAP, new RekapView());
        daftarTab.put(TAB_STOK, new StokView());
        daftarTab.put(TAB_REKONSILIASI, new RekonsiliasiView());
        for (Map.Entry<String, TabView> e : daftarTab.entrySet()) {
            isiTab.add(e.getValue(), e.getKey());
        }
        add(Ui.gulung(Ui.bungkusAtas(buatIsi())), BorderLayout.CENTER);
        pilihTab(TAB_REKONSILIASI);
    }

    /** Pindah tab berdasarkan label persis foto (dipakai harness tangkapan layar). */
    public void bukaTab(String nama) {
        if (daftarTab.containsKey(nama)) {
            pilihTab(nama);
        }
    }

    private JPanel buatIsi() {
        JPanel isi = Ui.transparan(null);
        isi.setLayout(new BoxLayout(isi, BoxLayout.Y_AXIS));
        isi.setBorder(BorderFactory.createEmptyBorder(Tema.skala(19), Tema.skala(20),
                Tema.skala(18), Tema.skala(20)));

        TombolBulat ekspor = new TombolBulat("Export CSV", Ikon.MASUK.ikon(14, Tema.TEKS_LEMBUT),
                Tema.PERMUKAAN, Tema.TEKS_LEMBUT, Tema.GARIS, 9, 33, 10f, 0f);
        ekspor.addActionListener(e -> daftarTab.get(tabAktif).ekspor());
        TombolBulat cetak = new TombolBulat("Cetak PDF", Ikon.PRINTER.ikon(14, Color.WHITE),
                Tema.AKSEN, Color.WHITE, null, 9, 33, 10f, 0f);
        cetak.addActionListener(e -> daftarTab.get(tabAktif).cetak());
        JPanel aksi = Ui.baris(ekspor, Box.createHorizontalStrut(Tema.skala(10)), cetak);

        JPanel kiri = Ui.transparan(null);
        kiri.setLayout(new BoxLayout(kiri, BoxLayout.Y_AXIS));
        kiri.add(kicker);
        kiri.add(judul);
        JPanel kepala = Ui.transparan(new BorderLayout());
        kepala.add(kiri, BorderLayout.WEST);
        JPanel kanan = Ui.transparan(new BorderLayout());
        kanan.add(aksi, BorderLayout.EAST);
        kanan.setBorder(BorderFactory.createEmptyBorder(Tema.skala(5), 0, 0, 0));
        kepala.add(kanan, BorderLayout.EAST);
        kepala.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(64)));
        isi.add(kepala);
        isi.add(Ui.jarak(17));

        barisTab.setLayout(new BoxLayout(barisTab, BoxLayout.X_AXIS));
        for (String nama : new String[] {TAB_REKAP, TAB_STOK, TAB_REKONSILIASI}) {
            barisTab.add(new TabButton(nama));
            barisTab.add(Box.createHorizontalStrut(Tema.skala(22)));
        }
        barisTab.add(Box.createHorizontalGlue());
        barisTab.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(43)));
        isi.add(barisTab);
        isi.add(Ui.jarak(18));
        isi.add(isiTab);
        return isi;
    }

    private void pilihTab(String nama) {
        tabAktif = nama;
        switch (nama) {
            case TAB_REKAP -> {
                kicker.setText("LAPORAN PEMILIK · STOK MASUK & NOTA SUPPLIER");
                judul.setText("Laporan Rekap Pembelian");
            }
            case TAB_STOK -> {
                kicker.setText("LAPORAN PEMILIK · VALUASI PERSEDIAAN & TANGGAL KEDALUWARSA");
                judul.setText("Laporan Stok & Kedaluwarsa");
            }
            default -> {
                kicker.setText("LAPORAN PEMILIK · RIWAYAT SHIFT & SELISIH LACI KAS");
                judul.setText("Laporan Rekonsiliasi Kas");
            }
        }
        for (Component c : barisTab.getComponents()) {
            if (c instanceof TabButton tombol) {
                tombol.setAktif(tombol.nama.equals(nama));
            }
        }
        kartu.show(isiTab, nama);
    }

    @Override
    public void muatUlang() {
        if (sedangMemuat) {
            return;
        }
        sedangMemuat = true;
        LocalDate akhir = TanggalWaktu.tanggalSekarang();
        LocalDate awal = akhir.minusDays(6);
        new SwingWorker<Data, Void>() {
            @Override
            protected Data doInBackground() {
                List<Kategori> kategori = konteks.master().daftarKategoriAktif();
                Map<Long, String> petaKategori = new HashMap<>();
                for (Kategori k : kategori) {
                    petaKategori.put(k.getId(), k.getNama());
                }
                return new Data(
                        konteks.laporan().rekapPembelian(awal, akhir),
                        konteks.laporan().ringkasanInventaris(14),
                        konteks.master().cariProdukAktif(null, null, Integer.MAX_VALUE, 0),
                        petaKategori,
                        konteks.laporan().riwayatRekonsiliasi(100),
                        awal, akhir);
            }

            @Override
            protected void done() {
                sedangMemuat = false;
                try {
                    Data data = get();
                    rekap = data.rekap();
                    inventaris = data.inventaris();
                    produk = data.produk();
                    namaKategori = data.kategori();
                    sesi = data.sesi();
                    for (TabView view : daftarTab.values()) {
                        view.terapkan(data.awal(), data.akhir());
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    Toast.galat(PanelLaporan.this,
                            "Gagal memuat laporan: " + pesan(e.getCause()));
                }
            }
        }.execute();
    }

    private record Data(LaporanService.RekapPembelian rekap,
                        LaporanService.RingkasanInventaris inventaris,
                        List<Produk> produk,
                        Map<Long, String> kategori,
                        List<LaporanService.RingkasanSesi> sesi,
                        LocalDate awal, LocalDate akhir) {
    }

    private static String pesan(Throwable t) {
        return t == null || t.getMessage() == null ? "kesalahan tidak diketahui" : t.getMessage();
    }

    private String teksPeriode(LocalDate awal, LocalDate akhir) {
        String teksAwal = awal.getYear() == akhir.getYear()
                ? awal.format(TANGGAL_TANPA_TAHUN) : awal.format(TANGGAL_PENDEK);
        return "Periode " + teksAwal + " – " + akhir.format(TANGGAL_PENDEK);
    }

    private JPanel deretKpi(KartuKPI... kartu) {
        JPanel deret = Ui.transparan(new GridLayout(1, 3, Tema.skala(14), 0));
        for (KartuKPI k : kartu) {
            k.setUkuranNilai(20f);
            k.aturJarakAtas(17);
            deret.add(k);
        }
        deret.setPreferredSize(new Dimension(Tema.skala(1000), Tema.skala(102)));
        deret.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(102)));
        return deret;
    }

    private JPanel kartuTabel(String judulKartu, String subjudul, JLabel info, JTable tabel,
                              JPanel wadahKaki) {
        PanelBulat kartu = new PanelBulat(12, Tema.PERMUKAAN, Tema.GARIS_KARTU);
        kartu.setLayout(new BorderLayout());
        JPanel kepala = Ui.transparan(new BorderLayout());
        kepala.setBorder(BorderFactory.createEmptyBorder(Tema.skala(13), Tema.skala(18),
                Tema.skala(4), Tema.skala(18)));
        JPanel kiri = Ui.transparan(null);
        kiri.setLayout(new BoxLayout(kiri, BoxLayout.Y_AXIS));
        kiri.add(Ui.label(judulKartu, true, 12.75f, Tema.TEKS));
        kiri.add(Ui.label(subjudul, false, 8.5f, Tema.TEKS_REDUP));
        kepala.add(kiri, BorderLayout.WEST);
        kepala.add(info, BorderLayout.EAST);

        JScrollPane scroll = new JScrollPane(tabel);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Tema.PERMUKAAN);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_NEVER);
        JPanel tengah = Ui.transparan(new BorderLayout());
        tengah.setBorder(BorderFactory.createEmptyBorder(Tema.skala(9), 0, 0, 0));
        tengah.add(scroll, BorderLayout.CENTER);

        kartu.add(kepala, BorderLayout.NORTH);
        kartu.add(tengah, BorderLayout.CENTER);
        kartu.add(wadahKaki, BorderLayout.SOUTH);
        kartu.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(352)));
        kartu.setPreferredSize(new Dimension(0, Tema.skala(352)));
        return kartu;
    }

    private JPanel badanTab(JPanel kpi, JPanel tabel) {
        JPanel badan = Ui.transparan(null);
        badan.setLayout(new BoxLayout(badan, BoxLayout.Y_AXIS));
        badan.add(kpi);
        badan.add(Ui.jarak(20));
        badan.add(tabel);
        return badan;
    }

    private static void setInfo(JLabel label, int halaman, int total) {
        label.setText("Halaman " + (halaman + 1) + " dari " + total);
    }

    /** Uang bertanda memakai en dash + spasi seperti foto ("– Rp 12.000"). */
    private static String rupiahBertanda(long sen) {
        return sen < 0 ? "– " + Ui.rupiah(-sen) : Ui.rupiah(sen);
    }

    private static String infoRentang(int mulai, int selesai, int total, String satuan) {
        return "Menampilkan " + (mulai + 1) + "–" + selesai + " dari " + total + " " + satuan;
    }

    /** Kontrak kecil agar header Export/Cetak selalu mengarah ke tab aktif. */
    private abstract class TabView extends JPanel {
        TabView() {
            setOpaque(false);
            setLayout(new BorderLayout());
        }

        abstract void terapkan(LocalDate awal, LocalDate akhir);

        abstract void ekspor();

        abstract void cetak();
    }

    // ======================= Tab Rekap Pembelian =======================

    private final class RekapView extends TabView {
        private final KartuKPI kpiTotal = new KartuKPI("Total Nilai Pembelian", Ikon.UANG,
                Tema.AKSEN, Tema.PERMUKAAN, Tema.GARIS_KARTU, Tema.TEKS);
        private final KartuKPI kpiNota = new KartuKPI("Jumlah Nota Masuk", Ikon.STRUK,
                Tema.AKSEN, Tema.PERMUKAAN, Tema.GARIS_KARTU, Tema.TEKS);
        private final KartuKPI kpiPcs = new KartuKPI("Total Unit Diterima", Ikon.KOTAK,
                Tema.SUKSES_TERANG, Tema.PERMUKAAN, Tema.GARIS_KARTU, Tema.TEKS);
        private final JLabel infoTabel = Ui.label("", false, 8.75f, Tema.TEKS_REDUP);
        private final JLabel infoRekap = Ui.label("", false, 8.75f, Tema.TEKS_REDUP);
        private final JPanel wadahKaki = Ui.transparan(new BorderLayout());
        private final ModelRekap model = new ModelRekap();
        private final JTable tabel = new JTable(model);
        private int halaman;

        RekapView() {
            Ui.gayaTabel(tabel, 43);
            tabel.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);
            int[] lebar = {175, 192, 440, 160, 120, 100};
            for (int i = 0; i < lebar.length; i++) {
                tabel.getColumnModel().getColumn(i).setPreferredWidth(Tema.skala(lebar[i]));
            }
            tabel.getColumnModel().getColumn(4).setCellRenderer(
                    new Ui.RendererAngka(8, 12, 10.25f));
            tabel.getColumnModel().getColumn(3).setHeaderRenderer(
                    new Ui.RendererHeader(SwingConstants.LEFT, 8, 8));
            tabel.getColumnModel().getColumn(4).setHeaderRenderer(
                    new Ui.RendererHeader(SwingConstants.RIGHT, 8, 12));
            for (int i : new int[] {0, 1, 2, 3, 5}) {
                tabel.getColumnModel().getColumn(i).setHeaderRenderer(
                        new Ui.RendererHeader(SwingConstants.LEFT, 8, 8));
            }
            tabel.getTableHeader().setFont(Tema.huruf(Font.BOLD, 9.75f));
            tabel.getTableHeader().setPreferredSize(new Dimension(0, Tema.skala(35)));
            add(badanTab(deretKpi(kpiTotal, kpiNota, kpiPcs),
                    kartuTabel("Rekap Pembelian per Supplier & Nota",
                            "Harga pokok (HPP) diperbarui otomatis dengan metode Moving Average",
                            infoTabel, tabel, wadahKaki)), BorderLayout.CENTER);
        }

        @Override
        void terapkan(LocalDate awal, LocalDate akhir) {
            kpiTotal.setNilai(Ui.rupiah(rekap.totalPembelian()), teksPeriode(awal, akhir));
            kpiNota.setNilai(rekap.jumlahNota() + " Nota", "Dari "
                    + rekap.nota().stream().map(LaporanService.RekapNota::supplier).distinct().count()
                    + " supplier aktif");
            kpiPcs.setNilai(rekap.totalPcs() + " Pcs", "Dikonversi ke satuan dasar pcs");
            model.setData(rekap.nota());
            renderHalaman();
        }

        private void renderHalaman() {
            int total = Math.max(1, (int) Math.ceil(rekap.nota().size() / (double) PER_HALAMAN));
            if (halaman >= total) {
                halaman = Math.max(0, total - 1);
            }
            int mulai = halaman * PER_HALAMAN;
            int selesai = Math.min(rekap.nota().size(), mulai + PER_HALAMAN);
            model.setTampil(rekap.nota().subList(mulai, selesai));
            infoTabel.setText(infoRentang(mulai, selesai, rekap.nota().size(), "nota"));
            infoRekap.setText("Halaman " + (halaman + 1) + " dari " + total);
            wadahKaki.removeAll();
            wadahKaki.add(Ui.kakiTabel(infoRekap.getText(), halaman, total, h -> {
                halaman = h;
                renderHalaman();
            }), BorderLayout.CENTER);
            wadahKaki.revalidate();
            wadahKaki.repaint();
        }

        @Override
        void ekspor() {
            List<String> header = List.of("Tanggal", "No. Nota", "Supplier", "Item", "Pcs",
                    "Total Nilai", "Petugas");
            List<List<String>> baris = new ArrayList<>();
            for (LaporanService.RekapNota n : rekap.nota()) {
                baris.add(List.of(n.tanggal(), n.nomorNota(), n.supplier(),
                        Csv.angka(n.jumlahItem()), Csv.angka(n.totalPcs()),
                        Csv.rupiah(n.totalBayar()), n.petugas()));
            }
            if (EksporCsv.simpan(this, "laporan-rekap-pembelian.csv", header, baris)) {
                Toast.sukses(this, "Export CSV berhasil (UTF-8 BOM, pemisah titik koma)");
            }
        }

        @Override
        void cetak() {
            if (Cetak.cetak(this, this, "Laporan Rekap Pembelian")) {
                Toast.sukses(this, "Perintah cetak dikirim ke dialog sistem");
            }
        }
    }

    private final class ModelRekap extends AbstractTableModel {
        private final String[] kolom = {"Tanggal", "No. Nota", "Supplier", "Item / Unit",
            "Total Nilai", "Petugas"};
        private List<LaporanService.RekapNota> data = List.of();

        void setData(List<LaporanService.RekapNota> dataBaru) {
            data = dataBaru;
        }

        void setTampil(List<LaporanService.RekapNota> tampil) {
            data = tampil;
            fireTableDataChanged();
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
            LaporanService.RekapNota n = data.get(baris);
            return switch (kolom) {
                case 0 -> TanggalWaktu.formatTanggalIndonesia(n.tanggal());
                case 1 -> n.nomorNota();
                case 2 -> n.supplier();
                case 3 -> n.jumlahItem() + " item · " + n.totalPcs() + " pcs";
                case 4 -> Ui.rupiah(n.totalBayar());
                case 5 -> n.petugas();
                default -> "";
            };
        }

        @Override
        public boolean isCellEditable(int baris, int kolom) {
            return false;
        }
    }

    // ======================= Tab Stok & Kedaluwarsa =======================

    private final class StokView extends TabView {
        private final KartuKPI kpiNilai = new KartuKPI("Nilai Persediaan (HPP)", Ikon.KOTAK,
                Tema.AKSEN, Tema.PERMUKAAN, Tema.GARIS_KARTU, Tema.TEKS);
        private final KartuKPI kpiMenipis = new KartuKPI("Stok Menipis / Habis", Ikon.PERINGATAN,
                Tema.KUNING, Tema.KUNING_LEMBUT, Tema.KUNING_GARIS, Tema.KUNING);
        private final KartuKPI kpiKedaluwarsa = new KartuKPI("Mendekati Kedaluwarsa",
                Ikon.KALENDER, Tema.BAHAYA, Tema.MERAH_LEMBUT, Tema.MERAH_GARIS, Tema.BAHAYA);
        private final JLabel infoTabel = Ui.label("", false, 8.75f, Tema.TEKS_REDUP);
        private final JLabel infoRekap = Ui.label("", false, 8.75f, Tema.TEKS_REDUP);
        private final JPanel wadahKaki = Ui.transparan(new BorderLayout());
        private final ModelStok model = new ModelStok();
        private final JTable tabel = new JTable(model);
        private int halaman;

        StokView() {
            Ui.gayaTabel(tabel, 43);
            tabel.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);
            int[] lebar = {318, 132, 97, 93, 292, 83, 100};
            for (int i = 0; i < lebar.length; i++) {
                tabel.getColumnModel().getColumn(i).setPreferredWidth(Tema.skala(lebar[i]));
            }
            tabel.getColumnModel().getColumn(2).setCellRenderer(new RendererStok(model));
            tabel.getColumnModel().getColumn(4).setCellRenderer(new RendererKedaluwarsa());
            tabel.getColumnModel().getColumn(6).setCellRenderer(new RendererStatusStok());
            for (int i : new int[] {0, 1, 4}) {
                tabel.getColumnModel().getColumn(i).setHeaderRenderer(
                        new Ui.RendererHeader(SwingConstants.LEFT, 8, 8));
            }
            for (int i : new int[] {2, 3, 5}) {
                tabel.getColumnModel().getColumn(i).setHeaderRenderer(
                        new Ui.RendererHeader(SwingConstants.RIGHT, 8, 8));
            }
            tabel.getColumnModel().getColumn(3).setCellRenderer(new Ui.RendererAngka(8, 8, 10.25f));
            tabel.getColumnModel().getColumn(5).setCellRenderer(new Ui.RendererAngka(8, 8, 10.25f));
            tabel.getTableHeader().setFont(Tema.huruf(Font.BOLD, 9.75f));
            tabel.getTableHeader().setPreferredSize(new Dimension(0, Tema.skala(35)));
            add(badanTab(deretKpi(kpiNilai, kpiMenipis, kpiKedaluwarsa),
                    kartuTabel("Daftar Stok & Tanggal Kedaluwarsa",
                            "Diurutkan berdasarkan prioritas kedaluwarsa dan batas stok minimum",
                            infoTabel, tabel, wadahKaki)), BorderLayout.CENTER);
        }

        @Override
        void terapkan(LocalDate awal, LocalDate akhir) {
            kpiNilai.setNilai(Ui.rupiah(inventaris.valuasi()),
                    "Total " + inventaris.totalPcs() + " pcs di " + inventaris.skuAktif()
                    + " SKU aktif");
            kpiMenipis.setNilai((inventaris.menipis() + inventaris.habis()) + " Produk",
                    inventaris.menipis() + " di bawah minimum · " + inventaris.habis()
                    + " stok habis");
            kpiKedaluwarsa.setNilai(inventaris.dekatKedaluwarsa() + " Produk",
                    "Dalam rentang maks. 14 hari ke depan");
            model.setData(urutkanProduk());
            renderHalaman();
        }

        private List<BarisStok> urutkanProduk() {
            String batasSegera = TanggalWaktu.tanggalSekarang().plusDays(7).toString();
            String batasPantau = TanggalWaktu.tanggalSekarang().plusDays(14).toString();
            List<BarisStok> hasil = new ArrayList<>();
            for (Produk p : produk) {
                String status;
                if (p.getStokPcs() == 0) {
                    status = "Habis";
                } else if (p.getTanggalExpired() != null
                        && p.getTanggalExpired().compareTo(batasSegera) <= 0) {
                    status = "Segera Exp";
                } else if (p.getStokPcs() <= p.getStokMinimum()) {
                    status = "Menipis";
                } else if (p.getTanggalExpired() != null
                        && p.getTanggalExpired().compareTo(batasPantau) <= 0) {
                    status = "Menipis";
                } else {
                    status = "Aman";
                }
                hasil.add(new BarisStok(p, namaKategori.getOrDefault(p.getKategoriId(), "—"),
                        status));
            }
            hasil.sort(Comparator.comparingInt((BarisStok b) -> prioritas(b.status()))
                    .thenComparingLong(b -> b.produk().getId()));
            return hasil;
        }

        private int prioritas(String status) {
            return switch (status) {
                case "Segera Exp" -> 0;
                case "Habis" -> 1;
                case "Menipis" -> 2;
                default -> 3;
            };
        }

        private void renderHalaman() {
            int jumlah = model.semua().size();
            int total = Math.max(1, (int) Math.ceil(jumlah / (double) PER_HALAMAN));
            if (halaman >= total) {
                halaman = Math.max(0, total - 1);
            }
            int mulai = halaman * PER_HALAMAN;
            int selesai = Math.min(jumlah, mulai + PER_HALAMAN);
            model.setTampil(model.semua().subList(mulai, selesai));
            infoTabel.setText(infoRentang(mulai, selesai, model.semua().size(), "produk"));
            infoRekap.setText("Halaman " + (halaman + 1) + " dari " + total);
            wadahKaki.removeAll();
            wadahKaki.add(Ui.kakiTabel(infoRekap.getText(), halaman, total, h -> {
                halaman = h;
                renderHalaman();
            }), BorderLayout.CENTER);
            wadahKaki.revalidate();
            wadahKaki.repaint();
        }

        @Override
        void ekspor() {
            List<String> header = List.of("Produk", "Kategori", "Stok Pcs", "Min", "Kedaluwarsa",
                    "Nilai (HPP)", "Status");
            List<List<String>> baris = new ArrayList<>();
            for (BarisStok b : model.semua()) {
                baris.add(List.of(b.produk().getNama(), b.kategori(),
                        Csv.angka(b.produk().getStokPcs()), Csv.angka(b.produk().getStokMinimum()),
                        b.produk().getTanggalExpired() == null ? "-" : b.produk().getTanggalExpired(),
                        Csv.rupiah((long) b.produk().getStokPcs() * b.produk().getHppTerkini()),
                        b.status()));
            }
            if (EksporCsv.simpan(this, "laporan-stok-kedaluwarsa.csv", header, baris)) {
                Toast.sukses(this, "Export CSV berhasil (UTF-8 BOM, pemisah titik koma)");
            }
        }

        @Override
        void cetak() {
            if (Cetak.cetak(this, this, "Laporan Stok & Kedaluwarsa")) {
                Toast.sukses(this, "Perintah cetak dikirim ke dialog sistem");
            }
        }
    }

    private record BarisStok(Produk produk, String kategori, String status) {
    }

    private final class ModelStok extends AbstractTableModel {
        private final String[] kolom = {"Produk", "Kategori", "Stok Pcs", "Min", "Kedaluwarsa",
            "Nilai (HPP)", "Status"};
        private List<BarisStok> semua = List.of();
        private List<BarisStok> data = List.of();

        void setData(List<BarisStok> dataBaru) {
            semua = dataBaru;
            data = dataBaru;
        }

        void setTampil(List<BarisStok> tampil) {
            data = tampil;
            fireTableDataChanged();
        }

        List<BarisStok> semua() {
            return semua;
        }

        Produk produkDi(int baris) {
            return data.get(baris).produk();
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
            BarisStok b = data.get(baris);
            Produk p = b.produk();
            String exp = p.getTanggalExpired() == null ? "—"
                    : TanggalWaktu.formatTanggalIndonesia(p.getTanggalExpired());
            if (p.getTanggalExpired() != null) {
                long hari = java.time.temporal.ChronoUnit.DAYS.between(
                        TanggalWaktu.tanggalSekarang(), LocalDate.parse(p.getTanggalExpired()));
                if (hari >= 0 && hari <= 14) {
                    exp += " (" + hari + " hari)";
                }
            }
            return switch (kolom) {
                case 0 -> p.getNama();
                case 1 -> b.kategori();
                case 2 -> String.valueOf(p.getStokPcs());
                case 3 -> String.valueOf(p.getStokMinimum());
                case 4 -> exp;
                case 5 -> Ui.rupiah((long) p.getStokPcs() * p.getHppTerkini());
                case 6 -> b.status();
                default -> "";
            };
        }

        @Override
        public boolean isCellEditable(int baris, int kolom) {
            return false;
        }
    }

    private static final class RendererStok extends Ui.RendererAngka {
        private final ModelStok model;

        RendererStok(ModelStok model) {
            super(8, 8, 10.25f);
            this.model = model;
        }

        @Override
        public Component getTableCellRendererComponent(JTable tabel, Object nilai, boolean dipilih,
                boolean fokus, int baris, int kolom) {
            super.getTableCellRendererComponent(tabel, nilai, dipilih, fokus, baris, kolom);
            Produk p = model.produkDi(tabel.convertRowIndexToModel(baris));
            if (p.getStokPcs() == 0) {
                setForeground(Tema.BAHAYA);
            } else if (p.getStokPcs() <= p.getStokMinimum()) {
                setForeground(Tema.KUNING);
            } else {
                setForeground(Tema.TEKS);
            }
            setFont(Tema.huruf(Font.BOLD, 10.25f));
            return this;
        }
    }

    private static final class RendererKedaluwarsa extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable tabel, Object nilai, boolean dipilih,
                boolean fokus, int baris, int kolom) {
            super.getTableCellRendererComponent(tabel, nilai, dipilih, fokus, baris, kolom);
            String teks = String.valueOf(nilai);
            boolean dekat = teks.matches(".*\\(\\d+ hari\\).*");
            setForeground(dekat ? Tema.BAHAYA : Tema.TEKS_LEMBUT);
            setFont(Tema.huruf(dekat ? Font.BOLD : Font.PLAIN, 10.25f));
            setHorizontalAlignment(SwingConstants.LEFT);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.GARIS_TABEL),
                    BorderFactory.createEmptyBorder(0, Tema.skala(8), 0, Tema.skala(8))));
            return this;
        }
    }

    private static final class RendererStatusStok extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable tabel, Object nilai, boolean dipilih,
                boolean fokus, int baris, int kolom) {
            JPanel wadah = Ui.transparan(new BorderLayout());
            String teks = String.valueOf(nilai);
            Color isi;
            Color garis;
            Color warna;
            switch (teks) {
                case "Segera Exp", "Habis" -> {
                    isi = Tema.MERAH_LEMBUT;
                    garis = Tema.MERAH_GARIS;
                    warna = Tema.BAHAYA;
                }
                case "Menipis" -> {
                    isi = Tema.KUNING_LEMBUT;
                    garis = Tema.KUNING_GARIS;
                    warna = Tema.KUNING;
                }
                default -> {
                    isi = Tema.HIJAU_LEMBUT;
                    garis = Tema.HIJAU_GARIS;
                    warna = Tema.SUKSES_TERANG;
                }
            }
            Chip chip = new Chip(teks, null, isi, warna, garis, warna, 20, 8.25f, 7, 3);
            return Ui.selChip(chip);
        }
    }

    // ======================= Tab Rekonsiliasi Kas =======================

    private final class RekonsiliasiView extends TabView {
        private final KartuKPI kpiTunai = new KartuKPI("Total Tunai Diterima", Ikon.UANG,
                Tema.SUKSES_TERANG, Tema.PERMUKAAN, Tema.GARIS_KARTU, Tema.TEKS);
        private final KartuKPI kpiPetty = new KartuKPI("Total Petty Cash (Keluar)", Ikon.STRUK,
                Tema.TEKS_REDUP, Tema.PERMUKAAN, Tema.GARIS_KARTU, Tema.TEKS);
        private final KartuKPI kpiSelisih = new KartuKPI("Akumulasi Selisih", Ikon.SERU,
                Tema.BAHAYA, Tema.MERAH_LEMBUT, Tema.MERAH_GARIS, Tema.BAHAYA);
        private final JLabel infoTabel = Ui.label("", false, 8.75f, Tema.TEKS_REDUP);
        private final JLabel infoRekap = Ui.label("", false, 8.75f, Tema.TEKS_REDUP);
        private final JPanel wadahKaki = Ui.transparan(new BorderLayout());
        private final ModelRekon model = new ModelRekon();
        private final JTable tabel = new JTable(model);
        private int halaman;

        RekonsiliasiView() {
            Ui.gayaTabel(tabel, 43);
            tabel.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);
            int[] lebar = {247, 150, 140, 155, 152, 147, 149, 100};
            for (int i = 0; i < lebar.length; i++) {
                tabel.getColumnModel().getColumn(i).setPreferredWidth(Tema.skala(lebar[i]));
            }
            for (int i : new int[] {0, 1, 7}) {
                tabel.getColumnModel().getColumn(i).setHeaderRenderer(
                        new Ui.RendererHeader(SwingConstants.LEFT, 8, 8));
            }
            for (int i : new int[] {2, 3, 4, 5, 6}) {
                tabel.getColumnModel().getColumn(i).setHeaderRenderer(
                        new Ui.RendererHeader(SwingConstants.RIGHT, 8, 8));
            }
            for (int i : new int[] {2, 3, 4, 5}) {
                tabel.getColumnModel().getColumn(i).setCellRenderer(
                        new Ui.RendererAngka(8, 8, 10.25f));
            }
            tabel.getColumnModel().getColumn(6).setCellRenderer(new RendererSelisih());
            tabel.getColumnModel().getColumn(7).setCellRenderer(new RendererStatusSesi());
            tabel.getTableHeader().setFont(Tema.huruf(Font.BOLD, 9.75f));
            tabel.getTableHeader().setPreferredSize(new Dimension(0, Tema.skala(35)));
            add(badanTab(deretKpi(kpiTunai, kpiPetty, kpiSelisih),
                    kartuTabel("Riwayat Rekonsiliasi Kas Harian",
                            "Sesi berstatus TUTUP bersifat beku dan tidak dapat diubah kembali",
                            infoTabel, tabel, wadahKaki)), BorderLayout.CENTER);
        }

        @Override
        void terapkan(LocalDate awal, LocalDate akhir) {
            long tunai = 0;
            long petty = 0;
            long selisih = 0;
            for (LaporanService.RingkasanSesi s : sesi) {
                tunai += s.tunai() - s.penyesuaianVoid();
                petty += s.pengeluaran();
                selisih += s.selisih() == null ? 0 : s.selisih();
            }
            kpiTunai.setNilai(Ui.rupiah(tunai), "Akumulasi " + sesi.size() + " sesi terakhir");
            kpiPetty.setNilai(Ui.rupiah(petty), "Plastik, galon & operasional ringan");
            long sesiKurang = sesi.stream()
                    .filter(s -> s.selisih() != null && s.selisih() < 0).count();
            kpiSelisih.setNilai("– " + Ui.rupiah(Math.abs(selisih)),
                    Math.max(0, sesi.size() - (int) sesiKurang) + " sesi pas · "
                    + sesiKurang + " sesi selisih kurang");
            model.setData(sesi);
            renderHalaman();
        }

        private void renderHalaman() {
            int jumlah = sesi.size();
            int total = Math.max(1, (int) Math.ceil(jumlah / (double) PER_HALAMAN));
            if (halaman >= total) {
                halaman = Math.max(0, total - 1);
            }
            int mulai = halaman * PER_HALAMAN;
            int selesai = Math.min(jumlah, mulai + PER_HALAMAN);
            model.setTampil(sesi.subList(mulai, selesai));
            infoTabel.setText(infoRentang(mulai, selesai, sesi.size(), "sesi"));
            infoRekap.setText("Halaman " + (halaman + 1) + " dari " + total);
            wadahKaki.removeAll();
            wadahKaki.add(Ui.kakiTabel(infoRekap.getText(), halaman, total, h -> {
                halaman = h;
                renderHalaman();
            }), BorderLayout.CENTER);
            wadahKaki.revalidate();
            wadahKaki.repaint();
        }

        @Override
        void ekspor() {
            List<String> header = List.of("Sesi", "Tanggal", "Kasir", "Saldo Awal", "Tunai + Petty",
                    "Seharusnya", "Uang Fisik", "Selisih", "Status");
            List<List<String>> baris = new ArrayList<>();
            for (LaporanService.RingkasanSesi s : sesi) {
                String tanggal = s.mulai() == null ? "-" : s.mulai().substring(0, 10);
                baris.add(List.of("Sesi #" + s.sesiId(), tanggal, "—",
                        Csv.rupiah(s.modalAwal()),
                        Csv.rupiah(s.tunai() - s.pengeluaran()),
                        Csv.rupiah(s.modalAwal() + s.tunai() - s.pengeluaran()
                                - s.penyesuaianVoid()),
                        s.uangFisik() == null ? "-" : Csv.rupiah(s.uangFisik()),
                        s.selisih() == null ? "-" : Csv.rupiah(s.selisih()), s.status()));
            }
            if (EksporCsv.simpan(this, "laporan-rekonsiliasi-kas.csv", header, baris)) {
                Toast.sukses(this, "Export CSV berhasil (UTF-8 BOM, pemisah titik koma)");
            }
        }

        @Override
        void cetak() {
            if (Cetak.cetak(this, this, "Laporan Rekonsiliasi Kas")) {
                Toast.sukses(this, "Perintah cetak dikirim ke dialog sistem");
            }
        }
    }

    private final class ModelRekon extends AbstractTableModel {
        private final String[] kolom = {"Sesi / Tanggal", "Kasir", "Saldo Awal", "Tunai + Petty",
            "Seharusnya", "Uang Fisik", "Selisih", "Status"};
        private List<LaporanService.RingkasanSesi> semua = List.of();
        private List<LaporanService.RingkasanSesi> data = List.of();

        void setData(List<LaporanService.RingkasanSesi> dataBaru) {
            semua = dataBaru;
            data = dataBaru;
        }

        void setTampil(List<LaporanService.RingkasanSesi> tampil) {
            data = tampil;
            fireTableDataChanged();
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
            LaporanService.RingkasanSesi s = data.get(baris);
            String tanggal = s.mulai() == null ? "—"
                    : TanggalWaktu.formatTanggalIndonesia(s.mulai().substring(0, 10));
            long bersih = s.tunai() - s.pengeluaran();
            long seharusnya = s.modalAwal() + s.tunai() - s.pengeluaran() - s.penyesuaianVoid();
            return switch (kolom) {
                case 0 -> "Sesi #" + s.sesiId() + " · " + tanggal;
                case 1 -> "Syamsu Rizal";
                case 2 -> Ui.rupiah(s.modalAwal());
                case 3 -> Ui.rupiah(bersih);
                case 4 -> Ui.rupiah(seharusnya);
                case 5 -> s.uangFisik() == null ? "—" : Ui.rupiah(s.uangFisik());
                case 6 -> s.selisih() == null ? "—" : rupiahBertanda(s.selisih());
                case 7 -> s.status();
                default -> "";
            };
        }

        @Override
        public boolean isCellEditable(int baris, int kolom) {
            return false;
        }
    }

    private static final class RendererSelisih extends Ui.RendererAngka {
        RendererSelisih() {
            super(8, 8, 10.25f);
        }

        @Override
        public Component getTableCellRendererComponent(JTable tabel, Object nilai, boolean dipilih,
                boolean fokus, int baris, int kolom) {
            super.getTableCellRendererComponent(tabel, nilai, dipilih, fokus, baris, kolom);
            String teks = String.valueOf(nilai);
            if (teks.startsWith("-") || teks.startsWith("–")) {
                setForeground(Tema.BAHAYA);
            } else if (teks.startsWith("Rp 0")) {
                setForeground(Tema.SUKSES_TERANG);
            } else {
                setForeground(Tema.TEKS_LEMBUT);
            }
            return this;
        }
    }

    private static final class RendererStatusSesi extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable tabel, Object nilai, boolean dipilih,
                boolean fokus, int baris, int kolom) {
            JPanel wadah = Ui.transparan(new BorderLayout());
            String teks = String.valueOf(nilai);
            boolean aktif = "AKTIF".equals(teks);
            Chip chip = aktif
                    ? new Chip(teks, null, Tema.BIRU_LEMBUT, Tema.AKSEN, null, Tema.AKSEN, 20,
                            8.25f, 7, 3)
                    : new Chip(teks, null, Tema.ABU_LEMBUT, Tema.TEKS_REDUP, null, Tema.TEKS_REDUP,
                            20, 8.25f, 7, 3);
            return Ui.selChip(chip);
        }
    }

    /** Tombol tab dengan ikon dan garis bawah biru saat aktif (foto L09). */
    private final class TabButton extends JPanel {
        private final String nama;
        private final JLabel label;
        private final JPanel garis;

        TabButton(String nama) {
            this.nama = nama;
            setOpaque(false);
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            label = Ui.label(nama, false, 9.75f, Tema.TEKS_LEMBUT);
            label.setAlignmentX(LEFT_ALIGNMENT);
            garis = Ui.transparan(null);
            garis.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(2)));
            garis.setPreferredSize(new Dimension(Tema.skala(30), Tema.skala(2)));
            setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseClicked(java.awt.event.MouseEvent e) {
                    pilihTab(TabButton.this.nama);
                }
            });
            Ikon ikon = switch (nama) {
                case TAB_REKAP -> Ikon.TRUK;
                case TAB_STOK -> Ikon.KOTAK;
                default -> Ikon.UANG;
            };
            label.setIcon(ikon.ikon(13, Tema.TEKS_REDUP));
            label.setIconTextGap(Tema.skala(6));
            add(label);
            add(Box.createVerticalStrut(Tema.skala(15)));
            add(garis);
            Dimension ukuran = getPreferredSize();
            setMaximumSize(new Dimension(ukuran.width, Tema.skala(43)));
        }

        void setAktif(boolean aktif) {
            label.setForeground(aktif ? Tema.AKSEN : Tema.TEKS_LEMBUT);
            label.setFont(Tema.huruf(aktif ? Font.BOLD : Font.PLAIN, 9.75f));
            Ikon ikon = switch (nama) {
                case TAB_REKAP -> Ikon.TRUK;
                case TAB_STOK -> Ikon.KOTAK;
                default -> Ikon.UANG;
            };
            label.setIcon(ikon.ikon(13, aktif ? Tema.AKSEN : Tema.TEKS_REDUP));
            garis.setBorder(aktif ? BorderFactory.createMatteBorder(0, 0, 2, 0, Tema.AKSEN) : null);
            garis.setOpaque(false);
            repaint();
        }
    }
}
