package com.sikasir.stok.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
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
import com.sikasir.stok.model.Penjualan;
import com.sikasir.stok.model.PenjualanDetail;
import com.sikasir.stok.model.Produk;
import com.sikasir.stok.model.SesiKasir;
import com.sikasir.stok.model.User;
import com.sikasir.stok.service.LaporanService;
import com.sikasir.stok.util.TanggalWaktu;

/** L02 Dashboard kasir: KPI hari ini, enam kartu menu, aktivitas terbaru, dan peringatan stok. */
public class PanelDashboard extends JPanel implements Layar {

    private static final Locale LOCALE_ID = Locale.forLanguageTag("id-ID");
    private static final DateTimeFormatter FORMAT_TANGGAL =
            DateTimeFormatter.ofPattern("EEEE, dd MMM yyyy", LOCALE_ID);

    private final KonteksAplikasi konteks;
    private final User pengguna;
    private final Consumer<String> navigasi;

    private final JLabel kicker = Ui.kicker("Ringkasan hari ini", Tema.TEKS_REDUP);
    private final JLabel sapaan;
    private final KartuKPI kpiOmzet;
    private final KartuKPI kpiTransaksi;
    private final KartuKPI kpiLaba;
    private final KartuKPI kpiMenipis;
    private final ModelAktivitas modelAktivitas = new ModelAktivitas();
    private final JTable tabelAktivitas = new JTable(modelAktivitas);
    private final JLabel infoAktivitas = Ui.label(" ", false, 8.75f, Tema.TEKS_REDUP);
    private final JPanel isiPeringatan = Ui.transparan(null);
    private final JLabel jumlahPeringatan = Ui.label("0 item", false, 8.75f, Tema.TEKS_REDUP);
    private final CardLayout kartuAktivitas = new CardLayout();
    private final JPanel wadahAktivitas = new JPanel(kartuAktivitas);
    private boolean sedangMemuat;

    public PanelDashboard(KonteksAplikasi konteks, User pengguna, Consumer<String> navigasi) {
        this.konteks = konteks;
        this.pengguna = pengguna;
        this.navigasi = navigasi;
        this.sapaan = Ui.label("Selamat datang, " + namaDepan(pengguna), true, 18.75f, Tema.TEKS);

        setOpaque(false);
        setLayout(new BorderLayout());
        kpiOmzet = new KartuKPI("Penjualan Hari Ini", Ikon.KASIR, Tema.AKSEN, Tema.PERMUKAAN,
                Tema.GARIS_KARTU, Tema.TEKS);
        kpiTransaksi = new KartuKPI("Jumlah Transaksi", Ikon.STRUK, Tema.AKSEN, Tema.PERMUKAAN,
                Tema.GARIS_KARTU, Tema.TEKS);
        kpiLaba = new KartuKPI("Laba Kotor", Ikon.GRAFIK, Tema.SUKSES_TERANG, Tema.PERMUKAAN,
                Tema.GARIS_KARTU, Tema.SUKSES_TERANG);
        kpiMenipis = new KartuKPI("Item Stok Menipis", Ikon.PERINGATAN, Tema.KUNING, Tema.KUNING_LEMBUT,
                Tema.KUNING_GARIS, Tema.KUNING);

        add(Ui.gulung(Ui.bungkusAtas(buatIsi())), BorderLayout.CENTER);
    }

    private JPanel buatIsi() {
        JPanel isi = Ui.transparan(null);
        isi.setLayout(new BoxLayout(isi, BoxLayout.Y_AXIS));
        isi.setBorder(BorderFactory.createEmptyBorder(Tema.skala(6), Tema.skala(20),
                Tema.skala(18), Tema.skala(20)));

        TombolBulat bukaPos = new TombolBulat("Buka POS", Ikon.KASIR.ikon(15, Color.WHITE),
                Tema.AKSEN, Color.WHITE, null, 8, 34, 10.5f, 0f);
        bukaPos.addActionListener(e -> navigasi.accept("POS Kasir"));
        JPanel teksKiri = Ui.transparan(null);
        teksKiri.setLayout(new BoxLayout(teksKiri, BoxLayout.Y_AXIS));
        sapaan.setBorder(BorderFactory.createEmptyBorder(Tema.skala(10), 0, 0, 0));
        teksKiri.add(kicker);
        teksKiri.add(sapaan);
        JPanel kepala = Ui.transparan(new BorderLayout());
        kepala.add(teksKiri, BorderLayout.WEST);
        JPanel kananKepala = Ui.transparan(new BorderLayout());
        kananKepala.add(bukaPos, BorderLayout.EAST);
        kananKepala.setBorder(BorderFactory.createEmptyBorder(Tema.skala(8), 0, 0, 0));
        kepala.add(kananKepala, BorderLayout.EAST);
        kepala.setPreferredSize(new Dimension(Tema.skala(100), Tema.skala(52)));
        kepala.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(52)));
        isi.add(kepala);
        isi.add(Ui.jarak(17));

        JPanel deretKpi = Ui.transparan(new GridLayout(1, 4, Tema.skala(14), 0));
        deretKpi.add(kpiOmzet);
        deretKpi.add(kpiTransaksi);
        deretKpi.add(kpiLaba);
        deretKpi.add(kpiMenipis);
        deretKpi.setPreferredSize(new Dimension(Tema.skala(1000), Tema.skala(105)));
        deretKpi.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(105)));
        isi.add(deretKpi);
        isi.add(Ui.jarak(17));

        JPanel menu = Ui.transparan(new GridLayout(2, 3, Tema.skala(14), Tema.skala(13)));
        menu.add(kartuMenu("POS Kasir", "Transaksi penjualan & cetak struk", Ikon.KASIR, "POS Kasir"));
        menu.add(kartuMenu("Master Data", "Produk, kategori, harga jual & stok", Ikon.KOTAK, "Master Data"));
        menu.add(kartuMenu("Pembelian", "Catat nota grosir & stok masuk", Ikon.TRUK, "Pembelian"));
        menu.add(kartuMenu("Stock Opname", "Cek fisik barang & penyesuaian stok", Ikon.PAPAN_CENTANG, "Stock Opname"));
        menu.add(kartuMenu("Tutup Kasir", "Rekonsiliasi laci uang harian", Ikon.BRANKAS, "Tutup Kasir"));
        JPanel kartuRiwayat = kartuMenu("Riwayat Shift",
                "Transaksi & ringkasan kas shift aktif", Ikon.JAM, null);
        // Keputusan K1 (F4.4): kartu membuka ringkasan sesi AKTIF + daftar struknya.
        pasangKlik(kartuRiwayat, this::bukaRiwayatShift);
        kartuRiwayat.setToolTipText("Ringkasan sesi kas aktif dan struk terbaru.");
        menu.add(kartuRiwayat);
        menu.setPreferredSize(new Dimension(Tema.skala(1000), Tema.skala(159)));
        menu.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(159)));
        isi.add(menu);
        isi.add(Ui.jarak(18));

        JPanel bawah = Ui.transparan(new BorderLayout(Tema.skala(16), 0));
        JPanel kartuPeringatan = buatKartuPeringatan();
        kartuPeringatan.setPreferredSize(new Dimension(Tema.skala(478), Tema.skala(207)));
        bawah.add(buatKartuAktivitas(), BorderLayout.CENTER);
        bawah.add(kartuPeringatan, BorderLayout.EAST);
        bawah.setPreferredSize(new Dimension(Tema.skala(1000), Tema.skala(207)));
        bawah.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(207)));
        isi.add(bawah);
        return isi;
    }

    private JPanel kartuMenu(String judul, String subjudul, Ikon ikon, String tujuan) {
        PanelBulat kartu = new PanelBulat(12, Tema.PERMUKAAN, Tema.GARIS_KARTU);
        kartu.setLayout(new BorderLayout());
        kartu.setBorder(BorderFactory.createEmptyBorder(Tema.skala(12), Tema.skala(14),
                Tema.skala(12), Tema.skala(14)));

        PanelBulat wadahIkon = new PanelBulat(9, Tema.AKSEN_LEMBUT, null);
        wadahIkon.setLayout(new BorderLayout());
        wadahIkon.setPreferredSize(new Dimension(Tema.skala(34), Tema.skala(34)));
        wadahIkon.setMinimumSize(new Dimension(Tema.skala(34), Tema.skala(34)));
        wadahIkon.setMaximumSize(new Dimension(Tema.skala(34), Tema.skala(34)));
        JLabel lambang = new JLabel(ikon.ikon(18, Tema.AKSEN));
        lambang.setHorizontalAlignment(SwingConstants.CENTER);
        wadahIkon.add(lambang, BorderLayout.CENTER);

        JPanel teks = Ui.transparan(null);
        teks.setLayout(new BoxLayout(teks, BoxLayout.Y_AXIS));
        teks.add(Ui.label(judul, true, 10.5f, Tema.TEKS));
        teks.add(Ui.label(subjudul, false, 8.75f, Tema.TEKS_REDUP));

        // Ikon tetap persegi 34x34 dan teks rata tengah vertikal seperti foto; sebelumnya
        // BorderLayout meregangkan wadah ikon setinggi kartu sehingga tampak lonjong.
        JPanel isi = Ui.transparan(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.gridx = 0;
        isi.add(wadahIkon, gbc);

        JPanel kanan = Ui.transparan(new GridBagLayout());
        GridBagConstraints gbcTeks = new GridBagConstraints();
        gbcTeks.gridx = 0;
        gbcTeks.gridy = 0;
        gbcTeks.weightx = 1;
        gbcTeks.anchor = GridBagConstraints.WEST;
        kanan.add(teks, gbcTeks);
        gbc.gridx = 1;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(0, Tema.skala(10), 0, 0);
        isi.add(kanan, gbc);
        kartu.add(isi, BorderLayout.CENTER);

        if (tujuan == null) {
            kartu.setToolTipText("Riwayat Shift dibangun pada F4.4.");
        } else {
            pasangKlik(kartu, () -> navigasi.accept(tujuan));
        }
        return kartu;
    }

    /** Pasang aksi klik pada kartu dan seluruh anaknya (label tidak meneruskan event ke induk). */
    private static void pasangKlik(Component komponen, Runnable aksi) {
        komponen.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        komponen.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                aksi.run();
            }
        });
        if (komponen instanceof java.awt.Container wadah) {
            for (Component anak : wadah.getComponents()) {
                pasangKlik(anak, aksi);
            }
        }
    }

    private JPanel buatKartuAktivitas() {
        PanelBulat kartu = Ui.kartu(16);
        kartu.setBorder(BorderFactory.createEmptyBorder(Tema.skala(13), Tema.skala(18),
                Tema.skala(2), Tema.skala(18)));
        JPanel kepala = Ui.transparan(new BorderLayout());
        kepala.add(Ui.label("Aktivitas Terbaru", true, 13f, Tema.TEKS), BorderLayout.WEST);
        kepala.add(infoAktivitas, BorderLayout.EAST);

        Ui.gayaTabel(tabelAktivitas, 45);
        tabelAktivitas.setRowHeight(Tema.skala(45));
        tabelAktivitas.getTableHeader().setPreferredSize(new Dimension(0, Tema.skala(26)));
        tabelAktivitas.getColumnModel().getColumn(0).setPreferredWidth(Tema.skala(55));
        tabelAktivitas.getColumnModel().getColumn(1).setPreferredWidth(Tema.skala(90));
        tabelAktivitas.getColumnModel().getColumn(2).setPreferredWidth(Tema.skala(80));
        tabelAktivitas.getColumnModel().getColumn(3).setPreferredWidth(Tema.skala(85));
        tabelAktivitas.getColumnModel().getColumn(4).setPreferredWidth(Tema.skala(78));
        Ui.rataKananHeader(tabelAktivitas, 3);
        tabelAktivitas.getColumnModel().getColumn(3).setCellRenderer(new Ui.RendererAngka());
        tabelAktivitas.getColumnModel().getColumn(4).setCellRenderer(new RendererStatus());
        tabelAktivitas.addMouseListener(new MouseAdapter() {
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
                int baris = tabelAktivitas.rowAtPoint(e.getPoint());
                if (baris >= 0 && e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    tabelAktivitas.setRowSelectionInterval(baris, baris);
                    bukaStruk(modelAktivitas.get(baris).getId());
                }
            }

            private void tampilkanPopover(MouseEvent e) {
                if (!e.isPopupTrigger()) {
                    return;
                }
                int baris = tabelAktivitas.rowAtPoint(e.getPoint());
                if (baris < 0) {
                    return;
                }
                tabelAktivitas.setRowSelectionInterval(baris, baris);
                popoverAktivitas(modelAktivitas.get(baris)).show(tabelAktivitas, e.getX(), e.getY());
            }
        });
        JScrollPane scroll = new JScrollPane(tabelAktivitas);
        // Foto: garis pemisah penuh tepat di atas baris judul kolom.
        scroll.setBorder(BorderFactory.createMatteBorder(Tema.skala(1), 0, 0, 0, Tema.GARIS_TABEL));
        scroll.getViewport().setBackground(Tema.PERMUKAAN);
        scroll.getVerticalScrollBar().setPreferredSize(new Dimension(0, 0));
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);

        JLabel kosong = Ui.label("Belum ada transaksi pada sesi ini.", false, 10f, Tema.TEKS_REDUP);
        kosong.setHorizontalAlignment(SwingConstants.CENTER);
        wadahAktivitas.setOpaque(false);
        wadahAktivitas.add(scroll, "tabel");
        wadahAktivitas.add(kosong, "kosong");

        JPanel isi = Ui.transparan(new BorderLayout());
        JPanel wadahTabel = Ui.transparan(new BorderLayout());
        wadahTabel.setBorder(BorderFactory.createEmptyBorder(Tema.skala(15), 0, 0, 0));
        wadahTabel.add(wadahAktivitas, BorderLayout.CENTER);
        isi.add(kepala, BorderLayout.NORTH);
        isi.add(wadahTabel, BorderLayout.CENTER);
        kartu.add(isi, BorderLayout.CENTER);
        return kartu;
    }

    /** Popover aksi baris transaksi (foto Interaksi Kecil) — tanpa menambah kolom. */
    private BarisPopoverAksi popoverAktivitas(Penjualan p) {
        BarisPopoverAksi popover = new BarisPopoverAksi();
        popover.tambah("Lihat Detail Struk", Ikon.STRUK, null, () -> bukaStruk(p.getId()));
        popover.tambah("Cetak Ulang Struk", Ikon.PRINTER, null, () -> bukaStruk(p.getId()));
        boolean pemilik = pengguna != null && "PEMILIK".equals(pengguna.getRole());
        if (pemilik) {
            popover.tambah("Void Transaksi (PIN Pemilik)", Ikon.HAPUS, Tema.BAHAYA, () -> {
                if (!"LUNAS".equals(p.getStatus())) {
                    Toast.peringatan(this, "Transaksi " + Ui.nomorTrx(p.getId()) + " sudah VOID.");
                    return;
                }
                new DialogVoidPIN(this, konteks, pengguna, p).setVisible(true);
                muatUlang();
            });
        }
        return popover;
    }

    private void bukaStruk(long penjualanId) {
        new DialogStruk(this, konteks, pengguna, penjualanId, this::muatUlang).setVisible(true);
    }

    /** Kartu "Riwayat Shift" (K1): ringkasan sesi aktif + daftar struk sesi tersebut. */
    private void bukaRiwayatShift() {
        new DialogRiwayatShift(this, konteks, pengguna, this::muatUlang).setVisible(true);
    }

    private JPanel buatKartuPeringatan() {
        PanelBulat kartu = new PanelBulat(14, Tema.PERMUKAAN, Tema.GARIS_KARTU);
        kartu.setLayout(new BorderLayout());
        // Baris peringatan pada foto menempel penuh ke tepi kartu; hanya judul yang menjorok.
        kartu.setPotongIsi(true);

        JPanel kepala = Ui.transparan(new BorderLayout());
        kepala.setBorder(BorderFactory.createEmptyBorder(Tema.skala(13), Tema.skala(19),
                Tema.skala(13), Tema.skala(19)));
        kepala.add(Ui.label("Peringatan", true, 13f, Tema.TEKS), BorderLayout.WEST);
        kepala.add(jumlahPeringatan, BorderLayout.EAST);

        // Latar baris peringatan menutup penuh lebar kartu seperti foto; sudut membulat
        // ditangani oleh potongan kartu, bukan oleh masing-masing baris.
        isiPeringatan.setLayout(new BoxLayout(isiPeringatan, BoxLayout.Y_AXIS));
        // Baris peringatan diletakkan di NORTH agar tingginya tetap 53 px; bila dipasang di
        // CENTER, BoxLayout membagi sisa tinggi kartu ke baris dan membuatnya memanjang.
        JPanel wadahBaris = Ui.transparan(new BorderLayout());
        wadahBaris.add(isiPeringatan, BorderLayout.NORTH);
        JPanel isi = Ui.transparan(new BorderLayout());
        isi.add(kepala, BorderLayout.NORTH);
        isi.add(wadahBaris, BorderLayout.CENTER);
        kartu.add(isi, BorderLayout.CENTER);
        return kartu;
    }

    @Override
    public void muatUlang() {
        if (sedangMemuat) {
            return;
        }
        sedangMemuat = true;
        LocalDate hariIni = TanggalWaktu.tanggalSekarang();
        kicker.setText("RINGKASAN HARI INI · " + hariIni.format(FORMAT_TANGGAL).toUpperCase(LOCALE_ID));
        new SwingWorker<Data, Void>() {
            @Override
            protected Data doInBackground() {
                LaporanService.RingkasanLabaRugi hari = konteks.laporan().labaRugi(hariIni, hariIni);
                LaporanService.RingkasanLabaRugi kemarin =
                        konteks.laporan().labaRugi(hariIni.minusDays(1), hariIni.minusDays(1));
                LaporanService.RingkasanInventaris inv = konteks.laporan().ringkasanInventaris(7);
                List<Produk> produk = konteks.master().cariProdukAktif(null, null, Integer.MAX_VALUE, 0);
                SesiKasir sesi = konteks.sesi().sesiAktif();
                List<Penjualan> penjualan = sesi == null ? List.of()
                        : konteks.penjualan().riwayatSesi(sesi.getId());
                // Jam stok habis = waktu transaksi terakhir yang memuat produk tersebut; dihitung
                // di latar agar EDT tidak menyentuh database.
                List<Penjualan> urutWaktu = new ArrayList<>(penjualan);
                urutWaktu.sort((a, b) -> a.getWaktu().compareTo(b.getWaktu()));
                Map<Long, String> jamHabis = new HashMap<>();
                for (Produk p : produk) {
                    if (p.getStokPcs() != 0) {
                        continue;
                    }
                    for (int i = urutWaktu.size() - 1; i >= 0; i--) {
                        Penjualan pj = urutWaktu.get(i);
                        if (!"LUNAS".equals(pj.getStatus())) {
                            continue;
                        }
                        if (memuatProduk(pj.getId(), p.getId())) {
                            jamHabis.put(p.getId(), TanggalWaktu.formatJam(pj.getWaktu()));
                            break;
                        }
                    }
                }
                return new Data(hari, kemarin, inv, produk, sesi, penjualan, jamHabis);
            }

            @Override
            protected void done() {
                sedangMemuat = false;
                try {
                    terapkan(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    infoAktivitas.setText("Gagal memuat data: " + pesan(e.getCause()));
                }
            }
        }.execute();
    }

    private record Data(LaporanService.RingkasanLabaRugi hariIni,
                        LaporanService.RingkasanLabaRugi kemarin,
                        LaporanService.RingkasanInventaris inventaris,
                        List<Produk> produk, SesiKasir sesi, List<Penjualan> penjualan,
                        Map<Long, String> jamHabis) {
    }

    private boolean memuatProduk(long penjualanId, long produkId) {
        for (PenjualanDetail d : konteks.penjualan().detail(penjualanId)) {
            if (d.getProdukId() == produkId) {
                return true;
            }
        }
        return false;
    }

    private void terapkan(Data data) {
        sapaan.setText(greeting() + ", " + namaDepan(pengguna));

        long omzet = data.hariIni().omzet();
        kpiOmzet.setNilai(Ui.rupiah(omzet), keteranganOmzet(data.kemarin().omzet(), omzet));
        kpiTransaksi.setNilai(data.hariIni().jumlahTransaksi() + " Struk",
                data.sesi() == null ? "Belum ada sesi kas AKTIF"
                        : "Sesi #" + data.sesi().getId() + " · Kasir: " + namaDepan(pengguna));
        long laba = data.hariIni().labaKotor();
        String margin = omzet <= 0 ? "Belum ada penjualan hari ini"
                : String.format(LOCALE_ID, "Margin rata-rata %.1f%%", laba * 100.0 / omzet);
        kpiLaba.setNilai(Ui.rupiah(laba), margin);
        int perhatian = data.inventaris().menipis() + data.inventaris().habis();
        kpiMenipis.setNilai(perhatian + " Perhatian",
                data.inventaris().menipis() + " menipis · " + data.inventaris().habis() + " habis");

        List<Penjualan> aktivitas = new ArrayList<>(data.penjualan());
        aktivitas.sort((a, b) -> Long.compare(b.getId(), a.getId()));
        if (aktivitas.size() > 3) {
            aktivitas = aktivitas.subList(0, 3);
        }
        modelAktivitas.setData(aktivitas);
        boolean ada = !aktivitas.isEmpty();
        kartuAktivitas.show(wadahAktivitas, ada ? "tabel" : "kosong");
        if (data.sesi() == null) {
            infoAktivitas.setText("Belum ada sesi aktif");
        } else if (data.sesi().getMulai() != null
                && data.sesi().getMulai().startsWith(TanggalWaktu.tanggalSekarang().toString())) {
            infoAktivitas.setText("Sesi #" + data.sesi().getId() + " hari ini");
        } else if (data.sesi().getMulai() != null && data.sesi().getMulai().length() >= 10) {
            infoAktivitas.setText("Sesi #" + data.sesi().getId() + " · "
                    + TanggalWaktu.formatTanggalIndonesia(data.sesi().getMulai().substring(0, 10)));
        } else {
            infoAktivitas.setText("Sesi #" + data.sesi().getId());
        }

        tampilkanPeringatan(data.produk(), data.inventaris(), data.jamHabis());
    }

    private static String keteranganOmzet(long kemarin, long hariIni) {
        if (kemarin <= 0) {
            return hariIni > 0 ? "Belum ada pembanding kemarin" : "Belum ada penjualan hari ini";
        }
        double persen = (hariIni - kemarin) * 100.0 / kemarin;
        return String.format(LOCALE_ID, "%+.1f%% vs kemarin", persen);
    }

    private void tampilkanPeringatan(List<Produk> produk, LaporanService.RingkasanInventaris inv,
                                     Map<Long, String> jamHabis) {
        isiPeringatan.removeAll();
        List<Produk> habis = new ArrayList<>();
        List<Produk> menipis = new ArrayList<>();
        List<Produk> kedaluwarsa = new ArrayList<>();
        String batas = TanggalWaktu.tanggalSekarang().plusDays(7).toString();
        for (Produk p : produk) {
            boolean lewat = p.getTanggalExpired() != null
                    && p.getTanggalExpired().compareTo(batas) <= 0;
            if (p.getStokPcs() == 0) {
                habis.add(p);
            } else if (lewat) {
                // Produk yang sekaligus menipis dan mendekati kedaluwarsa ditampilkan sebagai
                // peringatan kedaluwarsa (foto), tetapi tetap dihitung pada angka "menipis".
                kedaluwarsa.add(p);
            } else if (p.getStokPcs() <= p.getStokMinimum()) {
                menipis.add(p);
            }
            if (p.getStokPcs() > 0 && lewat && p.getStokPcs() <= p.getStokMinimum()
                    && !kedaluwarsa.contains(p)) {
                kedaluwarsa.add(p);
            }
        }
        int total = habis.size() + menipis.size()
                + (int) kedaluwarsa.stream().filter(p -> p.getStokPcs() > 0
                && p.getStokPcs() <= p.getStokMinimum()
                && !menipis.contains(p) && !habis.contains(p)).count();
        jumlahPeringatan.setText(total + " item");
        int ditampilkan = 0;
        for (Produk p : habis) {
            if (ditampilkan++ >= 3) {
                break;
            }
            String jam = jamHabis.get(p.getId());
            String teks = jam == null ? "Stok habis · perlu restok segera"
                    : "Stok habis sejak " + jam;
            isiPeringatan.add(barisPeringatan(p.getNama(), teks,
                    Tema.BARIS_MERAH, Tema.BAHAYA, Ikon.SERU));
        }
        for (Produk p : menipis) {
            if (ditampilkan++ >= 3) {
                break;
            }
            isiPeringatan.add(barisPeringatan(p.getNama(),
                    "Sisa " + p.getStokPcs() + " · minimum " + p.getStokMinimum(),
                    Tema.BARIS_KUNING, Tema.KUNING_TUA, Ikon.PERINGATAN));
        }
        for (Produk p : kedaluwarsa) {
            if (ditampilkan++ >= 3) {
                break;
            }
            long hari = java.time.temporal.ChronoUnit.DAYS.between(TanggalWaktu.tanggalSekarang(),
                    LocalDate.parse(p.getTanggalExpired()));
            String teks = hari < 0 ? "Sudah kedaluwarsa " + (-hari) + " hari lalu"
                    : "Kedaluwarsa " + hari + " hari lagi";
            isiPeringatan.add(barisPeringatan(p.getNama(), teks,
                    Tema.BARIS_KUNING, Tema.KUNING_TUA, Ikon.JAM));
        }
        if (total == 0) {
            JLabel aman = Ui.label("Semua stok aman. Tidak ada peringatan.", false, 9.5f, Tema.TEKS_REDUP);
            aman.setBorder(BorderFactory.createEmptyBorder(Tema.skala(6), 0, 0, 0));
            isiPeringatan.add(aman);
        }
        isiPeringatan.revalidate();
        isiPeringatan.repaint();
    }

    private JPanel barisPeringatan(String judul, String keterangan, Color isi,
                                   Color warna, Ikon ikon) {
        // Foto acuan: latar baris menempel penuh dari tepi kiri ke tepi kanan kartu, tanpa
        // sudut membulat dan tanpa jarak samping; hanya isi teks yang diberi padding.
        JPanel baris = new JPanel(new BorderLayout());
        baris.setBackground(isi);
        // Foto acuan memisahkan baris dengan garis tipis selebar kartu, bukan celah putih.
        baris.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.GARIS_KARTU),
                BorderFactory.createEmptyBorder(Tema.skala(9), Tema.skala(11),
                        Tema.skala(7), Tema.skala(13))));
        // Ikon sejajar dengan baris judul (bukan tengah dua baris): ruang bawah membuat
        // ikon naik ke garis judul seperti foto acuan.
        JLabel lambang = new JLabel(ikon.ikon(16, warna));
        lambang.setBorder(BorderFactory.createEmptyBorder(0, 0, Tema.skala(10), Tema.skala(7)));
        JPanel teks = Ui.transparan(null);
        teks.setLayout(new BoxLayout(teks, BoxLayout.Y_AXIS));
        teks.add(Ui.label(judul, true, 10.5f, Tema.TEKS));
        teks.add(Ui.label(keterangan, false, 8.5f, warna));
        // GridBag menaruh blok dua baris tepat di tengah tinggi baris, seperti foto acuan.
        JPanel tengah = Ui.transparan(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 1;
        gbc.anchor = GridBagConstraints.WEST;
        tengah.add(teks, gbc);
        baris.add(lambang, BorderLayout.WEST);
        baris.add(tengah, BorderLayout.CENTER);
        baris.setPreferredSize(new Dimension(Tema.skala(100), Tema.skala(53)));
        baris.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(53)));
        return baris;
    }

    private static String greeting() {
        int jam = TanggalWaktu.waktuSekarang().getHour();
        if (jam < 11) {
            return "Selamat pagi";
        }
        if (jam < 15) {
            return "Selamat siang";
        }
        if (jam < 19) {
            return "Selamat sore";
        }
        return "Selamat malam";
    }

    private static String namaDepan(User u) {
        String nama = u.getNamaLengkap() == null || u.getNamaLengkap().isBlank()
                ? u.getUsername() : u.getNamaLengkap().trim();
        return nama.split("\\s+")[0];
    }

    private static String pesan(Throwable t) {
        return t == null || t.getMessage() == null ? "kesalahan tidak diketahui" : t.getMessage();
    }

    private final class ModelAktivitas extends AbstractTableModel {
        private final String[] kolom = {"Waktu", "Transaksi", "Kasir", "Total", "Status"};
        private List<Penjualan> data = List.of();

        void setData(List<Penjualan> dataBaru) {
            data = dataBaru;
            fireTableDataChanged();
        }

        Penjualan get(int baris) {
            return data.get(baris);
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
            Penjualan p = data.get(baris);
            return switch (kolom) {
                case 0 -> TanggalWaktu.formatJam(p.getWaktu());
                case 1 -> Ui.nomorTrx(p.getId());
                case 2 -> namaDepan(pengguna);
                case 3 -> Ui.rupiah(p.getTotal());
                case 4 -> "LUNAS".equals(p.getStatus()) ? "Selesai" : "Void";
                default -> "";
            };
        }

        @Override
        public boolean isCellEditable(int baris, int kolom) {
            return false;
        }
    }

    /** Badge status transaksi (Selesai hijau, Void abu). */
    private static final class RendererStatus extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable tabel, Object nilai, boolean dipilih,
                                                       boolean fokus, int baris, int kolom) {
            String teks = String.valueOf(nilai);
            boolean lunas = "Selesai".equals(teks);
            Chip chip = lunas
                    ? new Chip(teks, Ikon.CENTANG_LINGKAR, Tema.HIJAU_LEMBUT, Tema.SUKSES_TERANG,
                            Tema.HIJAU_GARIS, Tema.SUKSES_TERANG, 20, 9.25f, 7, 3, 11)
                    : new Chip(teks, Ikon.SILANG_LINGKAR, Tema.ABU_LEMBUT, Tema.TEKS_REDUP,
                            Tema.GARIS, Tema.TEKS_REDUP, 20, 9.25f, 7, 3, 11);
            // selChip mempertahankan tinggi pil 20 px dan rata tengah vertikal; sebelumnya
            // BorderLayout meregangkan chip setinggi baris sehingga tampak seperti lingkaran.
            JPanel wadah = Ui.selChip(chip);
            wadah.setOpaque(true);
            wadah.setBackground(dipilih ? Tema.BIRU_LEMBUT : Tema.PERMUKAAN);
            return wadah;
        }
    }
}
