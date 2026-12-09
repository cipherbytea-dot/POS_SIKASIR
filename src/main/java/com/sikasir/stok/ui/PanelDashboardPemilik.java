package com.sikasir.stok.ui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;

import com.sikasir.stok.KonteksAplikasi;
import com.sikasir.stok.model.User;
import com.sikasir.stok.service.LaporanService;
import com.sikasir.stok.util.Csv;
import com.sikasir.stok.util.TanggalWaktu;

/**
 * L08 Dashboard Pemilik: laba/rugi penuh, kerugian susut, tren omzet, dan rekap per kategori.
 *
 * <p>Seluruh angka dihitung dari snapshot transaksi (VOID dikecualikan). Grafik digambar sendiri
 * dengan {@link Graphics2D} tanpa library chart (PLAN §3.5).
 */
public class PanelDashboardPemilik extends JPanel implements Layar {

    private static final Locale LOCALE_ID = Locale.forLanguageTag("id-ID");
    private static final DateTimeFormatter HARI = DateTimeFormatter.ofPattern("EEE", LOCALE_ID);
    private static final DateTimeFormatter TANGGAL_PENDEK =
            DateTimeFormatter.ofPattern("dd MMM", LOCALE_ID);
    private static final DateTimeFormatter TANGGAL_PANJANG =
            DateTimeFormatter.ofPattern("dd MMM yyyy", LOCALE_ID);

    private final KonteksAplikasi konteks;
    private final User pengguna;

    private final JLabel chipRentang = Ui.label("", true, 9.25f, Tema.TEKS_LEMBUT);
    private final KartuKPI kpiOmzet = new KartuKPI("Omzet Penjualan", Ikon.UANG, Tema.AKSEN,
            Tema.PERMUKAAN, Tema.GARIS_KARTU, Tema.TEKS);
    private final KartuKPI kpiHpp = new KartuKPI("Total HPP", Ikon.STRUK, Tema.TEKS_REDUP,
            Tema.PERMUKAAN, Tema.GARIS_KARTU, Tema.TEKS);
    private final KartuKPI kpiLaba = new KartuKPI("Laba Kotor", Ikon.GRAFIK, Tema.SUKSES_TERANG,
            Tema.PERMUKAAN, Tema.GARIS_KARTU, Tema.SUKSES_TERANG);
    private final KartuKPI kpiMargin = new KartuKPI("Margin Kotor", Ikon.PERSEN, Tema.AKSEN,
            Tema.PERMUKAAN, Tema.GARIS_KARTU, Tema.TEKS);

    private final JLabel nilaiSusut = Ui.label("—", true, 10.75f, Tema.BAHAYA);
    private final JLabel nilaiLabaBersih = Ui.label("—", true, 20f, Tema.SUKSES_TERANG);
    private final JLabel infoKategori = Ui.label("", false, 8.75f, Tema.TEKS_REDUP);

    private final GrafikTren grafik = new GrafikTren();
    private final JLabel labelPuncak = Ui.label("Puncak: —", true, 8.75f, Tema.AKSEN);
    private final ModelKategori modelKategori = new ModelKategori();
    private final JTable tabelKategori = new JTable(modelKategori);
    private final JPanel wadahKaki = Ui.transparan(new BorderLayout());

    private final TombolBulat[] tombolPeriode = new TombolBulat[4];
    private int periode = 1;
    private LocalDate dari = TanggalWaktu.tanggalSekarang().minusDays(6);
    private LocalDate sampai = TanggalWaktu.tanggalSekarang();
    private List<LaporanService.LabaKategori> kategori = List.of();
    private int halaman = 0;
    private static final int PER_HALAMAN = 4;
    private boolean sedangMemuat;

    public PanelDashboardPemilik(KonteksAplikasi konteks, User pengguna) {
        this.konteks = konteks;
        this.pengguna = pengguna;
        setOpaque(false);
        setLayout(new BorderLayout());
        add(Ui.gulung(Ui.bungkusAtas(buatIsi())), BorderLayout.CENTER);
    }

    private JPanel buatIsi() {
        JPanel isi = Ui.transparan(null);
        isi.setLayout(new BoxLayout(isi, BoxLayout.Y_AXIS));
        isi.setBorder(BorderFactory.createEmptyBorder(Tema.skala(15), Tema.skala(20),
                Tema.skala(18), Tema.skala(20)));

        isi.add(buatKepala());
        isi.add(Ui.jarak(21));
        isi.add(buatPemilihPeriode());
        isi.add(Ui.jarak(21));
        isi.add(buatDeretKpi());
        isi.add(Ui.jarak(21));
        isi.add(buatKartuSusut());
        isi.add(Ui.jarak(20));
        isi.add(buatBawah());
        return isi;
    }

    private JPanel buatKepala() {
        TombolBulat ekspor = new TombolBulat("Export CSV", Ikon.MASUK.ikon(14, Tema.TEKS_LEMBUT),
                Tema.PERMUKAAN, Tema.TEKS_LEMBUT, Tema.GARIS, 9, 33, 10f, 0f);
        ekspor.addActionListener(e -> eksporCsv());
        TombolBulat cetak = new TombolBulat("Cetak PDF", Ikon.PRINTER.ikon(14, Color.WHITE),
                Tema.AKSEN, Color.WHITE, null, 9, 33, 10f, 0f);
        cetak.addActionListener(e -> cetakPdf());
        JPanel aksi = Ui.baris(ekspor, Box.createHorizontalStrut(Tema.skala(10)), cetak);
        JPanel kepala = Ui.judulLayar("Dashboard pemilik · ringkasan laba/rugi & snapshot HPP",
                "Dashboard Pemilik — Laba Rugi", aksi);
        kepala.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(64)));
        return kepala;
    }

    private JPanel buatPemilihPeriode() {
        PanelBulat kartu = new PanelBulat(12, Tema.PERMUKAAN, Tema.GARIS_KARTU);
        kartu.setLayout(new BorderLayout());
        kartu.setBorder(BorderFactory.createEmptyBorder(Tema.skala(9), Tema.skala(16),
                Tema.skala(9), Tema.skala(14)));

        JPanel kiri = Ui.transparan(null);
        kiri.setLayout(new BoxLayout(kiri, BoxLayout.X_AXIS));
        String[] label = {"Hari ini", "7 hari", "Bulan ini", "Kustom"};
        for (int i = 0; i < label.length; i++) {
            final int indeks = i;
            TombolBulat tombol = new TombolBulat(label[i], null, Tema.PERMUKAAN, Tema.TEKS_LEMBUT,
                    Tema.GARIS, 18, 27, 9.5f, 0f);
            tombol.setPreferredSize(new Dimension(Tema.skala(i == 0 ? 78 : 84), Tema.skala(27)));
            tombol.setMaximumSize(tombol.getPreferredSize());
            tombol.setMinimumSize(tombol.getPreferredSize());
            tombol.addActionListener(e -> pilihPeriode(indeks));
            tombolPeriode[i] = tombol;
            kiri.add(tombol);
            if (i < label.length - 1) {
                kiri.add(Box.createHorizontalStrut(Tema.skala(8)));
            }
        }

        PanelBulat rentang = new PanelBulat(15, Tema.PERMUKAAN_LEMBUT, Tema.GARIS);
        rentang.setLayout(new BorderLayout());
        rentang.setBorder(BorderFactory.createEmptyBorder(Tema.skala(4), Tema.skala(12),
                Tema.skala(4), Tema.skala(12)));
        JPanel isiRentang = Ui.transparan(null);
        isiRentang.setLayout(new BoxLayout(isiRentang, BoxLayout.X_AXIS));
        JLabel kalender = new JLabel(Ikon.KALENDER.ikon(13, Tema.AKSEN));
        kalender.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, Tema.skala(7)));
        isiRentang.add(kalender);
        isiRentang.add(chipRentang);
        rentang.add(isiRentang, BorderLayout.CENTER);
        rentang.setPreferredSize(new Dimension(Tema.skala(196), Tema.skala(27)));
        rentang.setMaximumSize(rentang.getPreferredSize());
        JPanel kanan = Ui.transparan(new BorderLayout());
        kanan.add(rentang, BorderLayout.EAST);

        kartu.add(kiri, BorderLayout.WEST);
        kartu.add(kanan, BorderLayout.EAST);
        kartu.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(45)));
        kartu.setPreferredSize(new Dimension(0, Tema.skala(45)));
        return kartu;
    }

    private JPanel buatDeretKpi() {
        kpiOmzet.setUkuranNilai(20f);
        kpiHpp.setUkuranNilai(20f);
        kpiLaba.setUkuranNilai(20f);
        kpiMargin.setUkuranNilai(20f);
        JPanel deret = Ui.transparan(new GridLayout(1, 4, Tema.skala(14), 0));
        for (KartuKPI k : new KartuKPI[] {kpiOmzet, kpiHpp, kpiLaba, kpiMargin}) {
            k.aturJarakAtas(16);
            k.aturJarakKeterangan(5);
            deret.add(k);
        }
        deret.setPreferredSize(new Dimension(Tema.skala(1000), Tema.skala(98)));
        deret.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(98)));
        return deret;
    }

    private JPanel buatKartuSusut() {
        PanelBulat kartu = Ui.kartu(0);
        kartu.setBorder(BorderFactory.createEmptyBorder(Tema.skala(14), Tema.skala(18),
                Tema.skala(14), Tema.skala(18)));
        JPanel isi = Ui.transparan(null);
        isi.setLayout(new BoxLayout(isi, BoxLayout.Y_AXIS));

        JPanel atas = Ui.transparan(new BorderLayout());
        JPanel kiriAtas = Ui.transparan(null);
        kiriAtas.setLayout(new BoxLayout(kiriAtas, BoxLayout.X_AXIS));
        JLabel lambang = new JLabel(Ikon.KOTAK.ikon(14, Tema.KUNING));
        lambang.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, Tema.skala(8)));
        kiriAtas.add(lambang);
        kiriAtas.add(Ui.label("Kerugian Susut / Rusak (Audit Stock Opname)", false, 9.25f,
                Tema.TEKS_LEMBUT));
        atas.add(kiriAtas, BorderLayout.WEST);
        atas.add(nilaiSusut, BorderLayout.EAST);
        isi.add(atas);
        isi.add(Ui.jarak(9));

        JPanel bawah = Ui.transparan(new BorderLayout());
        JPanel kiriBawah = Ui.transparan(null);
        kiriBawah.setLayout(new BoxLayout(kiriBawah, BoxLayout.Y_AXIS));
        kiriBawah.add(Ui.label("Laba Setelah Susut", true, 13f, Tema.TEKS));
        kiriBawah.add(Ui.label("Pengeluaran petty cash hanya memengaruhi rekonsiliasi kas, "
                + "bukan laba/rugi", false, 8.5f, Tema.TEKS_REDUP));
        bawah.add(kiriBawah, BorderLayout.WEST);
        bawah.add(nilaiLabaBersih, BorderLayout.EAST);
        isi.add(bawah);

        kartu.add(isi, BorderLayout.CENTER);
        kartu.setPreferredSize(new Dimension(0, Tema.skala(101)));
        kartu.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(101)));
        return kartu;
    }

    private JPanel buatBawah() {
        JPanel bawah = Ui.transparan(new BorderLayout(Tema.skala(20), 0));
        bawah.add(buatKartuGrafik(), BorderLayout.WEST);
        bawah.add(buatKartuKategori(), BorderLayout.CENTER);
        bawah.setPreferredSize(new Dimension(Tema.skala(1000), Tema.skala(294)));
        bawah.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(294)));
        return bawah;
    }

    private JPanel buatKartuGrafik() {
        PanelBulat kartu = Ui.kartu(16);
        kartu.setBorder(BorderFactory.createEmptyBorder(Tema.skala(15), Tema.skala(18),
                Tema.skala(10), Tema.skala(16)));

        JPanel kepala = Ui.transparan(new BorderLayout());
        JPanel kiri = Ui.transparan(null);
        kiri.setLayout(new BoxLayout(kiri, BoxLayout.Y_AXIS));
        kiri.add(Ui.label("Tren Omzet 7 Hari", true, 13f, Tema.TEKS));
        kiri.add(Ui.label("Hari tertinggi ditandai warna biru utama", false, 8.5f, Tema.TEKS_REDUP));
        kepala.add(kiri, BorderLayout.WEST);
        JPanel kanan = Ui.transparan(new BorderLayout());
        kanan.add(labelPuncak, BorderLayout.EAST);
        kepala.add(kanan, BorderLayout.EAST);

        kartu.add(kepala, BorderLayout.NORTH);
        kartu.add(grafik, BorderLayout.CENTER);
        kartu.setPreferredSize(new Dimension(Tema.skala(578), Tema.skala(294)));
        kartu.setMaximumSize(new Dimension(Tema.skala(578), Integer.MAX_VALUE));
        return kartu;
    }

    private JPanel buatKartuKategori() {
        PanelBulat kartu = new PanelBulat(12, Tema.PERMUKAAN, Tema.GARIS_KARTU);
        kartu.setLayout(new BorderLayout());
        JPanel kepala = Ui.transparan(new BorderLayout());
        kepala.setBorder(BorderFactory.createEmptyBorder(Tema.skala(14), Tema.skala(18),
                Tema.skala(2), Tema.skala(18)));
        kepala.add(Ui.label("Rekap per Kategori", true, 13f, Tema.TEKS), BorderLayout.WEST);
        kepala.add(infoKategori, BorderLayout.EAST);

        Ui.gayaTabel(tabelKategori, 43);
        tabelKategori.setFont(Tema.huruf(Font.PLAIN, 10.25f));
        tabelKategori.getTableHeader().setPreferredSize(new Dimension(0, Tema.skala(32)));
        String[] kolom = {"Kategori", "Omzet", "HPP", "Laba Kotor", "Margin"};
        modelKategori.setKolom(kolom);
        tabelKategori.getColumnModel().getColumn(0).setPreferredWidth(Tema.skala(150));
        for (int i = 1; i <= 4; i++) {
            tabelKategori.getColumnModel().getColumn(i).setPreferredWidth(Tema.skala(110));
        }
        tabelKategori.getColumnModel().getColumn(1).setCellRenderer(new Ui.RendererAngka(8, 8, 10.25f));
        tabelKategori.getColumnModel().getColumn(2).setCellRenderer(new Ui.RendererAngka(8, 8, 10.25f));
        tabelKategori.getColumnModel().getColumn(3).setCellRenderer(new RendererLaba());
        tabelKategori.getColumnModel().getColumn(4).setCellRenderer(new RendererMargin());
        for (int i = 1; i <= 4; i++) {
            tabelKategori.getColumnModel().getColumn(i).setHeaderRenderer(
                    new Ui.RendererHeader(SwingConstants.RIGHT, 8, 8));
        }

        JScrollPane scroll = new JScrollPane(tabelKategori);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Tema.PERMUKAAN);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_NEVER);
        JPanel tengah = Ui.transparan(new BorderLayout());
        tengah.setBorder(BorderFactory.createEmptyBorder(Tema.skala(8), 0, 0, 0));
        tengah.add(scroll, BorderLayout.CENTER);

        kartu.add(kepala, BorderLayout.NORTH);
        kartu.add(tengah, BorderLayout.CENTER);
        kartu.add(wadahKaki, BorderLayout.SOUTH);
        return kartu;
    }

    private void pilihPeriode(int indeks) {
        periode = indeks;
        LocalDate hariIni = TanggalWaktu.tanggalSekarang();
        switch (indeks) {
            case 0 -> {
                dari = hariIni;
                sampai = hariIni;
            }
            case 1 -> {
                dari = hariIni.minusDays(6);
                sampai = hariIni;
            }
            case 2 -> {
                dari = hariIni.withDayOfMonth(1);
                sampai = hariIni;
            }
            default -> {
                if (!dialogKustom()) {
                    return;
                }
            }
        }
        halaman = 0;
        muatUlang();
    }

    private boolean dialogKustom() {
        JTextField mulai = new JTextField(dari.toString());
        JTextField akhir = new JTextField(sampai.toString());
        JPanel form = Ui.transparan(null);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.add(Ui.label("Tanggal mulai (YYYY-MM-DD)", false, 9.5f, Tema.TEKS_LEMBUT));
        form.add(mulai);
        form.add(Ui.jarak(8));
        form.add(Ui.label("Tanggal akhir (YYYY-MM-DD)", false, 9.5f, Tema.TEKS_LEMBUT));
        form.add(akhir);
        int hasil = JOptionPane.showConfirmDialog(this, form, "Rentang Kustom",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (hasil != JOptionPane.OK_OPTION) {
            return false;
        }
        try {
            LocalDate awal = LocalDate.parse(mulai.getText().trim());
            LocalDate akhirTanggal = LocalDate.parse(akhir.getText().trim());
            if (akhirTanggal.isBefore(awal)) {
                Toast.galat(this, "Tanggal akhir tidak boleh sebelum tanggal mulai.");
                return false;
            }
            dari = awal;
            sampai = akhirTanggal;
            return true;
        } catch (RuntimeException e) {
            Toast.galat(this, "Format tanggal harus YYYY-MM-DD.");
            return false;
        }
    }

    @Override
    public void muatUlang() {
        if (sedangMemuat) {
            return;
        }
        sedangMemuat = true;
        LocalDate awal = dari;
        LocalDate akhir = sampai;
        new SwingWorker<Data, Void>() {
            @Override
            protected Data doInBackground() {
                return new Data(
                        konteks.laporan().labaRugi(awal, akhir),
                        konteks.laporan().omzetHarian(awal, akhir),
                        konteks.laporan().labaPerKategori(awal, akhir));
            }

            @Override
            protected void done() {
                sedangMemuat = false;
                try {
                    terapkan(get(), awal, akhir);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    Toast.galat(PanelDashboardPemilik.this,
                            "Gagal memuat laporan: " + pesan(e.getCause()));
                }
            }
        }.execute();
    }

    private record Data(LaporanService.RingkasanLabaRugi ringkasan,
                        List<LaporanService.OmzetPerHari> harian,
                        List<LaporanService.LabaKategori> kategori) {
    }

    private void terapkan(Data data, LocalDate awal, LocalDate akhir) {
        terapkanPeriodeAktif();
        chipRentang.setText(teksRentang(awal, akhir));

        LaporanService.RingkasanLabaRugi r = data.ringkasan();
        kpiOmzet.setNilai(Ui.rupiah(r.omzet()),
                r.jumlahTransaksi() + " transaksi LUNAS");
        kpiOmzet.setKeterangan(r.jumlahTransaksi() + " transaksi LUNAS",
                Tema.SUKSES_TERANG, Ikon.TREN_NAIK);
        kpiHpp.setNilai(Ui.rupiah(r.hpp()), "Snapshot saat transaksi");
        kpiLaba.setNilai(Ui.rupiah(r.labaKotor()), "Omzet dikurangi HPP");
        String margin = r.omzet() <= 0 ? "—"
                : String.format(LOCALE_ID, "%.1f%%", r.labaKotor() * 100.0 / r.omzet());
        kpiMargin.setNilai(margin, "Transaksi VOID dikecualikan");

        nilaiSusut.setText("– " + Ui.rupiah(r.kerugianSusut()));
        nilaiLabaBersih.setText(Ui.rupiah(r.labaSetelahSusut()));

        grafik.setData(data.harian(), awal, akhir);
        long puncak = data.harian().stream().mapToLong(LaporanService.OmzetPerHari::omzet)
                .max().orElse(0);
        labelPuncak.setText("Puncak: " + Ui.rupiah(puncak));

        kategori = data.kategori();
        infoKategori.setText(kategori.size() + " kategori aktif");
        halaman = 0;
        renderKategori();
    }

    private void terapkanPeriodeAktif() {
        for (int i = 0; i < tombolPeriode.length; i++) {
            boolean aktif = i == periode;
            TombolBulat tombol = tombolPeriode[i];
            tombol.setIsi(aktif ? Tema.AKSEN : Tema.PERMUKAAN);
            tombol.setForeground(aktif ? Color.WHITE : Tema.TEKS_LEMBUT);
            tombol.setWarnaGaris(aktif ? null : Tema.GARIS);
        }
    }

    private void renderKategori() {
        int totalPages = totalHalaman();
        if (halaman >= totalPages) {
            halaman = Math.max(0, totalPages - 1);
        }
        int mulai = halaman * PER_HALAMAN;
        int selesai = Math.min(kategori.size(), mulai + PER_HALAMAN);
        modelKategori.setData(kategori.subList(mulai, selesai));
        String info = kategori.isEmpty() ? "Belum ada data kategori"
                : "Menampilkan " + (mulai + 1) + "–" + selesai + " dari " + kategori.size()
                + " kategori";
        wadahKaki.removeAll();
        wadahKaki.add(Ui.kakiTabel(info, halaman, totalPages, h -> {
            halaman = h;
            renderKategori();
        }), BorderLayout.CENTER);
        wadahKaki.revalidate();
        wadahKaki.repaint();
    }

    private int totalHalaman() {
        return Math.max(1, (int) Math.ceil(kategori.size() / (double) PER_HALAMAN));
    }

    private String teksRentang(LocalDate awal, LocalDate akhir) {
        if (awal.equals(akhir)) {
            return awal.format(TANGGAL_PANJANG);
        }
        String kiri = awal.format(TANGGAL_PENDEK);
        String kanan = akhir.format(TANGGAL_PANJANG);
        return kiri + " – " + kanan;
    }

    private void eksporCsv() {
        List<String> header = List.of("Kategori", "Omzet", "HPP", "Laba Kotor", "Margin");
        List<List<String>> baris = new ArrayList<>();
        for (LaporanService.LabaKategori k : kategori) {
            long hpp = k.omzet() - k.laba();
            String margin = k.omzet() <= 0 ? "0,0"
                    : String.format(LOCALE_ID, "%.1f", k.laba() * 100.0 / k.omzet());
            baris.add(List.of(k.kategori(), Csv.rupiah(k.omzet()), Csv.rupiah(hpp),
                    Csv.rupiah(k.laba()), margin.replace('.', ',')));
        }
        boolean berhasil = EksporCsv.simpan(this,
                "laporan-laba-rugi-" + sampai + ".csv", header, baris);
        if (berhasil) {
            Toast.sukses(this, "Export CSV berhasil (UTF-8 BOM, pemisah titik koma)");
        }
    }

    private void cetakPdf() {
        if (Cetak.cetak(this, this, "Dashboard Pemilik — Laba Rugi")) {
            Toast.sukses(this, "Perintah cetak dikirim ke dialog sistem");
        }
    }

    private static String pesan(Throwable t) {
        return t == null || t.getMessage() == null ? "kesalahan tidak diketahui" : t.getMessage();
    }

    private final class ModelKategori extends AbstractTableModel {
        private final String[] kolom = {"Kategori", "Omzet", "HPP", "Laba Kotor", "Margin"};
        private List<LaporanService.LabaKategori> data = List.of();

        void setKolom(String[] kolomBaru) {
            System.arraycopy(kolomBaru, 0, kolom, 0, kolom.length);
            fireTableStructureChanged();
        }

        void setData(List<LaporanService.LabaKategori> dataBaru) {
            data = dataBaru;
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
            LaporanService.LabaKategori k = data.get(baris);
            return switch (kolom) {
                case 0 -> k.kategori();
                case 1 -> Ui.rupiah(k.omzet());
                case 2 -> Ui.rupiah(k.omzet() - k.laba());
                case 3 -> Ui.rupiah(k.laba());
                case 4 -> k.omzet() <= 0 ? "—"
                        : String.format(LOCALE_ID, "%.1f%%", k.laba() * 100.0 / k.omzet());
                default -> "";
            };
        }

        @Override
        public boolean isCellEditable(int baris, int kolom) {
            return false;
        }
    }

    private static final class RendererLaba extends DefaultTableCellRenderer {
        @Override
        public java.awt.Component getTableCellRendererComponent(JTable tabel, Object nilai,
                boolean dipilih, boolean fokus, int baris, int kolom) {
            super.getTableCellRendererComponent(tabel, nilai, dipilih, fokus, baris, kolom);
            setForeground(Tema.SUKSES_TERANG);
            setFont(Tema.huruf(Font.BOLD, 10.25f));
            setHorizontalAlignment(SwingConstants.RIGHT);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.GARIS_TABEL),
                    BorderFactory.createEmptyBorder(0, Tema.skala(8), 0, Tema.skala(8))));
            return this;
        }
    }

    private static final class RendererMargin extends DefaultTableCellRenderer {
        @Override
        public java.awt.Component getTableCellRendererComponent(JTable tabel, Object nilai,
                boolean dipilih, boolean fokus, int baris, int kolom) {
            super.getTableCellRendererComponent(tabel, nilai, dipilih, fokus, baris, kolom);
            setForeground(Tema.TEKS);
            setFont(Tema.huruf(Font.BOLD, 10.25f));
            setHorizontalAlignment(SwingConstants.RIGHT);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.GARIS_TABEL),
                    BorderFactory.createEmptyBorder(0, Tema.skala(8), 0, Tema.skala(8))));
            return this;
        }
    }

    /** Grafik batang omzet harian: batang tertinggi berwarna aksen, sisanya abu lembut. */
    private static final class GrafikTren extends JPanel {

        private List<LaporanService.OmzetPerHari> data = List.of();

        GrafikTren() {
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(Tema.skala(18), Tema.skala(10),
                    Tema.skala(4), Tema.skala(6)));
        }

        /**
         * Isi slot grafik untuk SETIAP hari pada rentang, termasuk hari tanpa transaksi.
         * Foto L08 selalu menampilkan tujuh batang; hari kosong tetap muncul sebagai slot
         * rendah tanpa label nilai agar tidak mengarang omzet.
         */
        void setData(List<LaporanService.OmzetPerHari> dataBaru, LocalDate awal, LocalDate akhir) {
            java.util.Map<String, Long> peta = new java.util.HashMap<>();
            for (LaporanService.OmzetPerHari h : dataBaru) {
                peta.put(h.tanggal(), h.omzet());
            }
            List<LaporanService.OmzetPerHari> lengkap = new ArrayList<>();
            for (LocalDate t = awal; !t.isAfter(akhir); t = t.plusDays(1)) {
                lengkap.add(new LaporanService.OmzetPerHari(t.toString(),
                        peta.getOrDefault(t.toString(), 0L)));
            }
            data = lengkap;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (data.isEmpty()) {
                Graphics2D kosong = (Graphics2D) g.create();
                kosong.setColor(Tema.TEKS_REDUP);
                kosong.setFont(Tema.huruf(Font.PLAIN, 9.5f));
                kosong.drawString("Belum ada data omzet pada periode ini.", Tema.skala(10),
                        getHeight() / 2);
                kosong.dispose();
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setFont(Tema.huruf(Font.PLAIN, 8.25f));

            long maks = data.stream().mapToLong(LaporanService.OmzetPerHari::omzet).max().orElse(0);
            int lebar = getWidth();
            int tinggi = getHeight();
            int dasar = tinggi - Tema.skala(26);
            int atas = Tema.skala(18);
            int tinggiMaks = Math.max(1, dasar - atas);
            int jumlah = data.size();
            int lebarSel = lebar / Math.max(1, jumlah);
            int lebarBatang = Math.min(Tema.skala(28), (int) (lebarSel * 0.52));

            for (int i = 0; i < jumlah; i++) {
                LaporanService.OmzetPerHari hari = data.get(i);
                boolean kosong = hari.omzet() <= 0;
                boolean puncak = !kosong && hari.omzet() == maks;
                int tinggiBatang = kosong ? Tema.skala(10)
                        : Math.max(Tema.skala(6),
                                (int) Math.round(tinggiMaks * (hari.omzet() / (double) maks)));
                int pusat = i * lebarSel + lebarSel / 2;
                int x = pusat - lebarBatang / 2;
                int y = dasar - tinggiBatang;

                g2.setColor(kosong ? new Color(0xEDF0F4) : puncak ? Tema.AKSEN : new Color(0xE8EBEF));
                g2.fill(new RoundRectangle2D.Double(x, y, lebarBatang, tinggiBatang,
                        Tema.skala(7), Tema.skala(7)));

                if (!kosong) {
                    // Nilai di atas batang.
                    String nilai = ringkasOmzet(hari.omzet());
                    g2.setFont(Tema.huruf(puncak ? Font.BOLD : Font.PLAIN, 8.25f));
                    FontMetrics fm = g2.getFontMetrics();
                    g2.setColor(puncak ? Tema.AKSEN : Tema.TEKS_LEMBUT);
                    g2.drawString(nilai, pusat - fm.stringWidth(nilai) / 2,
                            y - Tema.skala(6));
                }

                // Label hari di bawah batang.
                String hariNama = LocalDate.parse(hari.tanggal()).format(HARI);
                g2.setFont(Tema.huruf(puncak ? Font.BOLD : Font.PLAIN, 8.5f));
                FontMetrics fmHari = g2.getFontMetrics();
                g2.setColor(puncak ? Tema.AKSEN : Tema.TEKS_LEMBUT);
                g2.drawString(hariNama, pusat - fmHari.stringWidth(hariNama) / 2,
                        tinggi - Tema.skala(8));
            }
            g2.setColor(Tema.GARIS);
            g2.setStroke(new BasicStroke(1f));
            g2.drawLine(Tema.skala(4), dasar + 1, lebar - Tema.skala(4), dasar + 1);
            g2.dispose();
        }

        private static String ringkasOmzet(long sen) {
            long rupiah = sen / 100;
            if (rupiah >= 1_000_000) {
                return String.format(LOCALE_ID, "%.1f jt", rupiah / 1_000_000.0);
            }
            if (rupiah >= 1_000) {
                return (rupiah / 1_000) + " rb";
            }
            return Ui.rupiah(sen);
        }
    }
}
