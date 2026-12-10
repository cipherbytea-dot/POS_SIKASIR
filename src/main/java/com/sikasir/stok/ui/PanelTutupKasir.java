package com.sikasir.stok.ui;

import java.awt.BorderLayout;
import java.awt.Color;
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
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingWorker;

import com.sikasir.stok.KonteksAplikasi;
import com.sikasir.stok.model.Penjualan;
import com.sikasir.stok.model.SesiKasir;
import com.sikasir.stok.model.User;
import com.sikasir.stok.service.SesiService;
import com.sikasir.stok.util.TanggalWaktu;

/**
 * L07 Tutup Kasir: rekonsiliasi laci pada layar penuh tanpa sidebar.
 *
 * <p>Dialog konfirmasi PIN Kasir dijadwalkan pada F4.3; tombol penutupan &amp; buka sesi
 * ditampilkan persis foto namun nonaktif dengan alasan tertulis (keputusan pemilik repo).
 */
public class PanelTutupKasir extends JPanel implements Layar {

    private final KonteksAplikasi konteks;
    private final User pengguna;
    private final Runnable aksiKembali;

    private final Chip chipSesi = new Chip("Sesi —", Ikon.KASIR, Tema.BIRU_LEMBUT, Tema.AKSEN_GELAP,
            null, Tema.AKSEN, 24, 9.5f, 12, 6);
    private final Chip chipStruk = new Chip("0 Struk LUNAS", null, Tema.ABU_LEMBUT,
            Tema.TEKS_LEMBUT, Tema.GARIS, Tema.TEKS_LEMBUT, 22, 8.75f, 10, 4);
    private final JLabel subSesi = Ui.label(" ", false, 9f, Tema.TEKS_REDUP);
    private final JLabel nilaiModal = Ui.label("—", true, 10.25f, Tema.TEKS);
    private final JLabel nilaiTunai = Ui.label("—", true, 10.25f, Tema.SUKSES_TERANG);
    private final JLabel nilaiNonTunai = Ui.label("—", true, 10.25f, Tema.TEKS);
    private final JLabel nilaiTotal = Ui.label("—", true, 10.25f, Tema.TEKS);
    private final JLabel nilaiKeluar = Ui.label("—", true, 10.25f, Tema.BAHAYA);
    private final JLabel nilaiVoid = Ui.label("—", true, 10.25f, Tema.TEKS);
    private final JLabel nilaiSaldo = Ui.label("—", true, 21f, Tema.AKSEN);
    private final JTextField inputFisik = new JTextField();
    private final JLabel labelSelisih = Ui.label(" ", true, 12.5f, Tema.TEKS);
    private final JLabel keteranganSelisih = Ui.label(" ", false, 9.25f, Tema.TEKS_LEMBUT);
    private final JLabel ikonBanner = new JLabel();
    private final PanelBulat banner = new PanelBulat(10, Tema.ABU_LEMBUT, Tema.GARIS);
    private final JLabel infoSesi = Ui.label(" ", false, 9f, Tema.TEKS_REDUP);
    private final JTextField catatan = new JTextField();
    private final TombolBulat tombolBuka = new TombolBulat("Buka Sesi Kas",
            Ikon.KASIR.ikon(14, Tema.TEKS_LEMBUT), Tema.PERMUKAAN, Tema.TEKS_LEMBUT,
            Tema.GARIS, 8, 32, 10f, 0f);
    private final TombolBulat tombolCetak = new TombolBulat("Cetak Rekap",
            Ikon.PRINTER.ikon(14, Tema.TEKS_LEMBUT), Tema.PERMUKAAN, Tema.TEKS_LEMBUT,
            Tema.GARIS, 8, 34, 10f, 0f);
    private final TombolBulat tombolTutup = new TombolBulat("Konfirmasi & Tutup Kasir",
            Ikon.BRANKAS.ikon(14, Color.WHITE), Tema.AKSEN, Color.WHITE, null, 8, 34, 10f, 0f);

    private SesiService.RingkasanRekonsiliasi ringkasan;
    private boolean sedangMemuat;

    public PanelTutupKasir(KonteksAplikasi konteks, User pengguna, Runnable aksiKembali) {
        this.konteks = konteks;
        this.pengguna = pengguna;
        this.aksiKembali = aksiKembali;
        setOpaque(true);
        setBackground(Tema.LATAR);
        setLayout(new BorderLayout());
        tombolBuka.addActionListener(e -> bukaSesi());
        tombolCetak.addActionListener(e -> cetakRekap());
        tombolTutup.addActionListener(e -> konfirmasiTutup());
        add(buatKepala(), BorderLayout.NORTH);
        add(buatIsi(), BorderLayout.CENTER);
    }

    private JPanel buatKepala() {
        JPanel kepala = new JPanel(new BorderLayout());
        kepala.setBackground(Tema.PERMUKAAN);
        kepala.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.GARIS_TERANG),
                BorderFactory.createEmptyBorder(Tema.skala(12), Tema.skala(24), Tema.skala(12), Tema.skala(24))));

        TombolBulat kembali = new TombolBulat("Dashboard", Ikon.PANAH_KIRI.ikon(15, Tema.TEKS),
                Tema.PERMUKAAN, Tema.TEKS, Tema.GARIS, 8, 32, 10f, 0f);
        kembali.addActionListener(e -> aksiKembali.run());

        PanelBulat lambang = new PanelBulat(9, Tema.AKSEN, null);
        lambang.setLayout(new BorderLayout());
        lambang.setPreferredSize(new Dimension(Tema.skala(32), Tema.skala(32)));
        lambang.setMinimumSize(new Dimension(Tema.skala(32), Tema.skala(32)));
        lambang.setMaximumSize(new Dimension(Tema.skala(32), Tema.skala(32)));
        JLabel isiLambang = new JLabel(Ikon.LOGO.ikon(18, Color.WHITE, 1.9f));
        isiLambang.setHorizontalAlignment(JLabel.CENTER);
        lambang.add(isiLambang, BorderLayout.CENTER);

        JPanel teks = Ui.transparan(null);
        teks.setLayout(new BoxLayout(teks, BoxLayout.Y_AXIS));
        teks.add(Ui.label("Rekonsiliasi Kas Harian", true, 14f, Tema.TEKS));
        teks.add(Ui.label("Tutup Kasir · Akses Kasir", false, 9f, Tema.TEKS_REDUP));

        JPanel kiri = Ui.transparan(null);
        kiri.setLayout(new BoxLayout(kiri, BoxLayout.X_AXIS));
        kiri.add(kembali);
        kiri.add(Box.createHorizontalStrut(Tema.skala(16)));
        kiri.add(lambang);
        kiri.add(Box.createHorizontalStrut(Tema.skala(9)));
        kiri.add(teks);

        tombolBuka.setEnabled(false);
        tombolBuka.setToolTipText("Tutup sesi kas berjalan terlebih dahulu.");
        JPanel kanan = Ui.transparan(null);
        kanan.setLayout(new BoxLayout(kanan, BoxLayout.X_AXIS));
        kanan.add(chipSesi);
        kanan.add(Box.createHorizontalStrut(Tema.skala(12)));
        kanan.add(tombolBuka);

        kepala.add(kiri, BorderLayout.WEST);
        kepala.add(kanan, BorderLayout.EAST);
        return kepala;
    }

    private javax.swing.JComponent buatIsi() {
        JPanel isi = Ui.transparan(null);
        isi.setLayout(new BoxLayout(isi, BoxLayout.Y_AXIS));
        isi.setBorder(BorderFactory.createEmptyBorder(Tema.skala(18), Tema.skala(24),
                Tema.skala(16), Tema.skala(24)));

        // Foto: kolom Ringkasan lebih lebar (±552 px) daripada kolom Uang Fisik (±509 px).
        JPanel duaKolom = Ui.transparan(new GridBagLayout());
        GridBagConstraints kolom = new GridBagConstraints();
        kolom.gridy = 0;
        kolom.fill = GridBagConstraints.BOTH;
        kolom.weighty = 1;
        kolom.gridx = 0;
        kolom.weightx = 1;
        kolom.insets = new Insets(0, 0, 0, Tema.skala(19));
        duaKolom.add(buatRingkasan(), kolom);
        JPanel uangFisik = buatUangFisik();
        // Numpad punya lebar preferensi ±545 px; kunci kolom kanan ke lebar foto agar
        // sisa ruang diberikan ke kolom Ringkasan, bukan melebarkan kolom kanan.
        uangFisik.setPreferredSize(new Dimension(Tema.skala(509),
                uangFisik.getPreferredSize().height));
        uangFisik.setMinimumSize(new Dimension(Tema.skala(509), 0));
        kolom.gridx = 1;
        kolom.weightx = 0;
        kolom.insets = new Insets(0, 0, 0, 0);
        duaKolom.add(uangFisik, kolom);
        duaKolom.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(430)));
        isi.add(duaKolom);
        isi.add(Ui.jarak(16));
        isi.add(buatCatatan());
        isi.add(Ui.jarak(14));
        isi.add(buatBanner());
        isi.add(Ui.jarak(14));
        isi.add(buatKaki());

        // Foto: badan rekonsiliasi selebar ±1.078 px di tengah, bukan melebar penuh.
        int lebarBadan = Tema.skala(1128);
        int tinggiBadan = isi.getPreferredSize().height;
        isi.setMaximumSize(new Dimension(lebarBadan, tinggiBadan));
        isi.setPreferredSize(new Dimension(lebarBadan, tinggiBadan));
        JPanel baris = Ui.transparan(null);
        baris.setLayout(new BoxLayout(baris, BoxLayout.X_AXIS));
        baris.add(Box.createHorizontalGlue());
        baris.add(isi);
        baris.add(Box.createHorizontalGlue());
        JPanel pembungkus = Ui.transparan(null);
        pembungkus.setLayout(new BoxLayout(pembungkus, BoxLayout.Y_AXIS));
        pembungkus.add(baris);
        return Ui.gulung(pembungkus);
    }

    private JPanel buatRingkasan() {
        PanelBulat kartu = Ui.kartu(18);
        JPanel isi = Ui.transparan(null);
        isi.setLayout(new BoxLayout(isi, BoxLayout.Y_AXIS));

        JPanel kepala = Ui.transparan(new BorderLayout());
        kepala.add(Ui.label("Ringkasan Sistem", true, 13.5f, Tema.TEKS), BorderLayout.WEST);
        kepala.add(chipStruk, BorderLayout.EAST);
        isi.add(kepala);
        isi.add(subSesi);
        isi.add(Ui.jarak(14));

        isi.add(baris("Modal Awal Laci", nilaiModal));
        isi.add(Ui.jarak(6));
        isi.add(baris("Penjualan Tunai (LUNAS sesi ini)", nilaiTunai));
        isi.add(Ui.jarak(6));
        isi.add(baris("Penjualan Non-Tunai", nilaiNonTunai));
        isi.add(Ui.jarak(8));
        JPanel garis = Ui.transparan(null);
        garis.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Tema.GARIS));
        garis.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        isi.add(garis);
        isi.add(Ui.jarak(8));
        isi.add(baris("Total Penjualan Sesi Ini", nilaiTotal));
        isi.add(Ui.jarak(6));
        isi.add(baris("Pengeluaran / Petty Cash", nilaiKeluar));
        isi.add(Ui.jarak(6));
        isi.add(baris("Penyesuaian Void (Lintas Sesi)", nilaiVoid));

        isi.add(Box.createVerticalGlue());
        PanelBulat saldo = new PanelBulat(10, Tema.BIRU_LEMBUT, null);
        saldo.setLayout(new BorderLayout());
        saldo.setBorder(BorderFactory.createEmptyBorder(Tema.skala(18), Tema.skala(14),
                Tema.skala(18), Tema.skala(14)));
        JPanel teks = Ui.transparan(null);
        teks.setLayout(new BoxLayout(teks, BoxLayout.Y_AXIS));
        teks.add(Ui.label("Saldo Seharusnya", true, 9.5f, Tema.TEKS));
        teks.add(Ui.label("Modal + Tunai LUNAS − Pengeluaran − Void", false, 8.5f, Tema.TEKS_REDUP));
        saldo.add(teks, BorderLayout.WEST);
        saldo.add(nilaiSaldo, BorderLayout.EAST);
        saldo.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(80)));
        saldo.setPreferredSize(new Dimension(0, Tema.skala(80)));
        isi.add(saldo);

        kartu.add(isi, BorderLayout.CENTER);
        return kartu;
    }

    private JPanel baris(String label, JLabel nilai) {
        JPanel b = Ui.transparan(new BorderLayout());
        b.add(Ui.label(label, false, 10f, Tema.TEKS_LEMBUT), BorderLayout.WEST);
        b.add(nilai, BorderLayout.EAST);
        return b;
    }

    private JPanel buatUangFisik() {
        PanelBulat kartu = Ui.kartu(18);
        JPanel isi = Ui.transparan(null);
        isi.setLayout(new BoxLayout(isi, BoxLayout.Y_AXIS));

        JPanel kepala = Ui.transparan(new BorderLayout());
        kepala.add(Ui.label("Uang Fisik di Laci", true, 13.5f, Tema.TEKS), BorderLayout.WEST);
        kepala.add(Ui.label("Input numpad atau keyboard", false, 8.5f, Tema.TEKS_REDUP), BorderLayout.EAST);
        isi.add(kepala);
        isi.add(Ui.jarak(12));

        PanelBulat wadahInput = new PanelBulat(9, Tema.PERMUKAAN, Tema.AKSEN);
        wadahInput.setLayout(new BorderLayout());
        wadahInput.setBorder(BorderFactory.createEmptyBorder(Tema.skala(4), Tema.skala(12),
                Tema.skala(4), Tema.skala(12)));
        wadahInput.add(Ui.label("Rp", false, 10.5f, Tema.TEKS_REDUP), BorderLayout.WEST);
        inputFisik.setOpaque(false);
        inputFisik.setBorder(BorderFactory.createEmptyBorder(0, Tema.skala(8), 0, 0));
        inputFisik.setFont(Tema.huruf(Font.BOLD, 18f));
        inputFisik.setForeground(Tema.TEKS);
        inputFisik.setHorizontalAlignment(JTextField.RIGHT);
        inputFisik.putClientProperty("JTextField.placeholderText", "0");
        inputFisik.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                hitungLokal();
            }

            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                hitungLokal();
            }

            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                hitungLokal();
            }
        });
        wadahInput.add(inputFisik, BorderLayout.CENTER);
        wadahInput.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(48)));
        wadahInput.setPreferredSize(new Dimension(Tema.skala(300), Tema.skala(48)));
        isi.add(wadahInput);
        isi.add(Ui.jarak(12));

        NumpadPanel numpad = new NumpadPanel(this::tekanNumpad);
        isi.add(numpad);
        // Foto menampilkan tombol "HITUNG SELISIH"; sesuai permintaan pemilik repo tombol itu
        // dihapus karena selisih sudah dihitung otomatis setiap angka Uang Fisik berubah.
        JLabel petunjuk = Ui.label("Selisih dihitung otomatis saat Uang Fisik diisi.",
                false, 8.75f, Tema.TEKS_REDUP);
        petunjuk.setAlignmentX(LEFT_ALIGNMENT);
        petunjuk.setBorder(BorderFactory.createEmptyBorder(Tema.skala(10), Tema.skala(2), 0, 0));
        isi.add(petunjuk);
        isi.add(Box.createVerticalGlue());

        kartu.add(isi, BorderLayout.CENTER);
        return kartu;
    }

    private JPanel buatCatatan() {
        PanelBulat kartu = Ui.kartu(14);
        JPanel isi = Ui.transparan(null);
        isi.setLayout(new BoxLayout(isi, BoxLayout.Y_AXIS));
        JLabel judulCatatan = Ui.label("Catatan Selisih (wajib diisi bila selisih tidak nol)",
                false, 9.25f, Tema.TEKS_LEMBUT);
        judulCatatan.setAlignmentX(LEFT_ALIGNMENT);
        isi.add(judulCatatan);
        isi.add(Ui.jarak(7));        catatan.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Tema.GARIS, 1, true),
                BorderFactory.createEmptyBorder(Tema.skala(8), Tema.skala(11),
                        Tema.skala(8), Tema.skala(11))));
        catatan.setFont(Tema.huruf(Font.PLAIN, 10.25f));
        catatan.setForeground(Tema.TEKS);
        catatan.putClientProperty("JTextField.placeholderText",
                "Contoh: uang receh kembalian kurang Rp 12.000, perlu verifikasi struk");
        isi.add(catatan);
        kartu.add(isi, BorderLayout.CENTER);
        kartu.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(82)));
        return kartu;
    }

    private JPanel buatBanner() {
        banner.setLayout(new BorderLayout());
        banner.setBorder(BorderFactory.createEmptyBorder(Tema.skala(12), Tema.skala(16),
                Tema.skala(12), Tema.skala(16)));
        JPanel teks = Ui.transparan(null);
        teks.setLayout(new BoxLayout(teks, BoxLayout.Y_AXIS));
        teks.add(labelSelisih);
        teks.add(keteranganSelisih);
        JPanel kiri = Ui.transparan(null);
        kiri.setLayout(new BoxLayout(kiri, BoxLayout.X_AXIS));
        kiri.add(ikonBanner);
        kiri.add(Box.createHorizontalStrut(Tema.skala(10)));
        kiri.add(teks);

        tombolCetak.setEnabled(false);
        tombolTutup.setEnabled(false);
        tombolTutup.setToolTipText("Belum ada sesi kas AKTIF.");
        JPanel kanan = Ui.transparan(null);
        kanan.setLayout(new BoxLayout(kanan, BoxLayout.X_AXIS));
        kanan.add(tombolCetak);
        kanan.add(Box.createHorizontalStrut(Tema.skala(10)));
        kanan.add(tombolTutup);

        banner.add(kiri, BorderLayout.WEST);
        banner.add(kanan, BorderLayout.EAST);
        banner.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(72)));
        JPanel bungkus = Ui.transparan(new BorderLayout());
        bungkus.add(banner, BorderLayout.CENTER);
        return bungkus;
    }

    private JPanel buatKaki() {
        PanelBulat kaki = new PanelBulat(8, Tema.PERMUKAAN, Tema.GARIS_KARTU);
        kaki.setLayout(new BorderLayout());
        kaki.setBorder(BorderFactory.createEmptyBorder(Tema.skala(8), Tema.skala(14),
                Tema.skala(8), Tema.skala(14)));
        kaki.add(infoSesi, BorderLayout.WEST);
        kaki.add(Ui.label("Penutupan membutuhkan PIN Kasir · Sesi TUTUP bersifat beku",
                false, 8.75f, Tema.TEKS_REDUP), BorderLayout.EAST);
        kaki.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(34)));
        return kaki;
    }

    private void bukaSesi() {
        new DialogBukaSesi(this, konteks, pengguna, this::muatUlang).setVisible(true);
    }

    private void cetakRekap() {
        if (ringkasan == null) {
            Toast.galat(this, "Belum ada sesi kas AKTIF untuk dicetak.");
            return;
        }
        if (Cetak.cetak(this, this, "Rekap Kas Harian")) {
            Toast.sukses(this, "Rekap kas harian dikirim ke printer.");
        }
    }

    private void konfirmasiTutup() {
        Long fisik = Ui.parseRupiah(inputFisik.getText());
        if (fisik == null) {
            Toast.galat(this, "Isi Uang Fisik terlebih dahulu sebelum menutup kasir.");
            inputFisik.requestFocusInWindow();
            return;
        }
        new DialogPINKonfirmasi(this, konteks, pengguna, fisik, catatan.getText(),
                this::muatUlang).setVisible(true);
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
                SesiKasir sesi = konteks.sesi().sesiAktif();
                if (sesi == null) {
                    return new Data(null, null, 0, "—");
                }
                SesiService.RingkasanRekonsiliasi r = konteks.sesi().pratinjau(null);
                List<Penjualan> penjualan = konteks.penjualan().riwayatSesi(sesi.getId());
                int lunas = 0;
                for (Penjualan p : penjualan) {
                    if ("LUNAS".equals(p.getStatus())) {
                        lunas++;
                    }
                }
                String namaPembuka = "—";
                long pembukaId = sesi.getDibukaOlehUserId();
                for (var u : konteks.master().cariPengguna("")) {
                    if (u.id() == pembukaId) {
                        namaPembuka = u.namaLengkap();
                        break;
                    }
                }
                return new Data(sesi, r, lunas, namaPembuka);
            }

            @Override
            protected void done() {
                sedangMemuat = false;
                Data data;
                try {
                    data = get();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                } catch (ExecutionException e) {
                    keteranganSelisih.setText("Gagal membaca data sesi: " + pesan(e.getCause()));
                    return;
                }
                terapkan(data);
            }
        }.execute();
    }

    private record Data(SesiKasir sesi, SesiService.RingkasanRekonsiliasi ringkasan,
                        int jumlahLunas, String namaPembuka) {
    }

    private void terapkan(Data data) {
        ringkasan = data.ringkasan;
        SesiKasir sesi = data.sesi();
        if (sesi == null) {
            chipSesi.setTeks("Tidak ada sesi");
            chipStruk.setTeks("0 Struk LUNAS");
            subSesi.setText("Belum ada sesi kas AKTIF");
            infoSesi.setText("Tidak ada sesi AKTIF — buka sesi kas terlebih dahulu.");
            nilaiModal.setText("—");
            nilaiTunai.setText("—");
            nilaiNonTunai.setText("—");
            nilaiTotal.setText("—");
            nilaiKeluar.setText("—");
            nilaiVoid.setText("—");
            nilaiSaldo.setText("—");
            tampilkanBanner(0, Tema.ABU_LEMBUT, Tema.GARIS, "Belum ada sesi kas AKTIF",
                    "Buka sesi kas terlebih dahulu untuk mulai berjualan.", Ikon.INFO, Tema.TEKS_REDUP);
            tombolBuka.setEnabled(true);
            tombolBuka.setToolTipText("Buka sesi kas baru");
            tombolCetak.setEnabled(false);
            tombolTutup.setEnabled(false);
            tombolTutup.setToolTipText("Belum ada sesi kas AKTIF.");
            return;
        }
        chipSesi.setTeks("Sesi #" + sesi.getId() + " · " + statusText(sesi.getStatus()));
        chipStruk.setTeks(data.jumlahLunas() + " Struk LUNAS");
        subSesi.setText("Satu laci bersama · Sesi #" + sesi.getId() + " ("
                + TanggalWaktu.formatTanggalIndonesia(sesi.getMulai().substring(0, 10)) + ")");
        nilaiModal.setText(Ui.rupiah(ringkasan.modalAwal()));
        nilaiTunai.setText("+ " + Ui.rupiah(ringkasan.tunaiPenjualan()));
        nilaiNonTunai.setText(Ui.rupiah(0));
        nilaiTotal.setText(Ui.rupiah(ringkasan.tunaiPenjualan()));
        nilaiKeluar.setText("− " + Ui.rupiah(ringkasan.pengeluaran()));
        nilaiVoid.setText(Ui.rupiah(ringkasan.penyesuaianVoid()));
        nilaiSaldo.setText(Ui.rupiah(ringkasan.saldoSeharusnya()));
        infoSesi.setText("Sesi #" + sesi.getId() + " · Dibuka oleh " + data.namaPembuka()
                + " pukul " + TanggalWaktu.formatJam(sesi.getMulai()) + " · Status: " + sesi.getStatus());
        tombolBuka.setEnabled(false);
        tombolBuka.setToolTipText("Tutup sesi kas berjalan terlebih dahulu.");
        tombolCetak.setEnabled(true);
        tombolTutup.setEnabled(true);
        tombolTutup.setToolTipText("Konfirmasi penutupan dengan PIN Kasir.");
        hitungLokal();
    }

    private static String statusText(String status) {
        return "AKTIF".equals(status) ? "Aktif" : "Tutup";
    }

    private void tekanNumpad(String kunci) {
        if (NumpadPanel.HAPUS.equals(kunci)) {
            String t = inputFisik.getText().replaceAll("[^0-9]", "");
            if (!t.isEmpty()) {
                t = t.substring(0, t.length() - 1);
            }
            inputFisik.setText(t.isEmpty() ? "" : Ui.angkaRupiah(Long.parseLong(t) * 100));
            return;
        }
        String angka = inputFisik.getText().replaceAll("[^0-9]", "") + kunci;
        angka = angka.replaceFirst("^0+(?=\\d)", "");
        if (angka.length() > 15) {
            return;
        }
        long rupiah;
        try {
            rupiah = Long.parseLong(angka);
        } catch (NumberFormatException e) {
            return;
        }
        inputFisik.setText(Ui.angkaRupiah(rupiah * 100));
    }

    private void hitungLokal() {
        if (ringkasan == null) {
            return;
        }
        terapkanNilai();
    }

    private void terapkanNilai() {
        Long fisik = Ui.parseRupiah(inputFisik.getText());
        long saldo = ringkasan.saldoSeharusnya();
        if (fisik == null) {
            tampilkanBanner(0, Tema.ABU_LEMBUT, Tema.GARIS, "Uang fisik belum diisi",
                    "Masukkan jumlah uang di laci untuk menghitung selisih.", Ikon.INFO, Tema.TEKS_REDUP);
            return;
        }
        long selisih = fisik - saldo;
        if (selisih == 0) {
            tampilkanBanner(0, Tema.HIJAU_LEMBUT, Tema.HIJAU_GARIS, "COCOK · Tidak ada selisih",
                    "Uang fisik " + Ui.rupiah(fisik) + " sama dengan saldo seharusnya "
                            + Ui.rupiah(saldo) + ".", Ikon.CENTANG, Tema.SUKSES_TERANG);
        } else if (selisih < 0) {
            tampilkanBanner(selisih, Tema.MERAH_LEMBUT, Tema.MERAH_GARIS,
                    "SELISIH · Kurang " + Ui.rupiah(-selisih),
                    "Uang fisik " + Ui.rupiah(fisik) + " dibanding saldo seharusnya " + Ui.rupiah(saldo) + ".",
                    Ikon.PERINGATAN, Tema.BAHAYA);
        } else {
            tampilkanBanner(selisih, Tema.KUNING_LEMBUT, Tema.KUNING_GARIS,
                    "SELISIH · Lebih " + Ui.rupiah(selisih),
                    "Uang fisik " + Ui.rupiah(fisik) + " dibanding saldo seharusnya " + Ui.rupiah(saldo) + ".",
                    Ikon.PERINGATAN, Tema.KUNING);
        }
    }

    private void tampilkanBanner(long selisih, Color isi, Color garis, String judul,
                                 String keterangan, Ikon ikon, Color warna) {
        banner.setIsi(isi);
        banner.setGaris(garis);
        labelSelisih.setText(judul);
        labelSelisih.setForeground(warna);
        keteranganSelisih.setText(keterangan);
        ikonBanner.setIcon(ikon.ikon(22, warna));
        banner.revalidate();
        banner.repaint();
    }

    private static String pesan(Throwable t) {
        return t == null || t.getMessage() == null ? "kesalahan tidak diketahui" : t.getMessage();
    }
}
