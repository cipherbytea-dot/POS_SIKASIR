package com.sikasir.stok.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.Arrays;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.logging.Logger;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingWorker;
import javax.print.PrintService;
import javax.print.PrintServiceLookup;

import com.sikasir.stok.KonteksAplikasi;
import com.sikasir.stok.model.User;
import com.sikasir.stok.service.AuthService;

/**
 * Kartu login (L01) persis foto {@code ui-referensi/Login.png}.
 *
 * <p>Dua peran: KASIR (PIN 6 digit) dan OWNER/PEMILIK (kata sandi + PIN). Seluruh pemrosesan
 * kredensial berjalan di luar EDT (SwingWorker); lockout 5×30 detik ditangani AuthService.
 * Status printer di kaki kartu adalah hasil deteksi nyata ({@code PrintServiceLookup}).
 */
public class PanelMasuk extends JPanel {

    private static final Logger LOG = Logger.getLogger(PanelMasuk.class.getName());

    private static final int LEBAR_KARTU = 405;
    private static final int TINGGI_KARTU = 483;
    private static final double JARAK_GRID = 18.75;

    private final KonteksAplikasi konteks;
    private final Consumer<User> saatMasuk;

    private final KolomTeks usernameKasir = KolomTeks.teks();
    private final KolomTeks pinKasir = KolomTeks.sandi();
    private final KolomTeks usernamePemilik = KolomTeks.teks();
    private final KolomTeks sandiPemilik = KolomTeks.sandi();
    private final KolomTeks pinPemilik = KolomTeks.sandi();

    private final java.awt.CardLayout kartuForm = new java.awt.CardLayout();
    private final JPanel isiForm = new JPanel(kartuForm);
    private JPanel formKasir;
    private JPanel formPemilik;
    private PanelBulat kartu;

    private final JCheckBox ingat = new JCheckBox("Ingat perangkat ini", true);
    private final JPanel panelGalat = new JPanel(new BorderLayout());
    private final JLabel labelGalat = new JLabel();
    private JLabel labelPrinter;

    private TombolBulat tabKasir;
    private TombolBulat tabPemilik;
    private TombolBulat tombolMasuk;

    private boolean modePemilik;

    public PanelMasuk(KonteksAplikasi konteks, Consumer<User> saatMasuk, String usernameAwal) {
        super(new GridBagLayout());
        this.konteks = konteks;
        this.saatMasuk = saatMasuk;
        setOpaque(false);
        setBackground(Tema.LATAR_MASUK);

        tambahKartu();
        isiAwal(usernameAwal);
        deteksiPrinter();
    }

    // ------------------------------------------------------------------ kartu

    private void tambahKartu() {
        kartu = new PanelBulat(16, Tema.PERMUKAAN, Tema.GARIS_KARTU);
        kartu.setBayangan(true);
        kartu.setLayout(new BorderLayout());
        kartu.setPreferredSize(new Dimension(LEBAR_KARTU, TINGGI_KARTU));
        kartu.add(buatKepala(), BorderLayout.NORTH);
        kartu.add(buatBadan(), BorderLayout.CENTER);
        kartu.add(buatKaki(), BorderLayout.SOUTH);
        java.awt.GridBagConstraints gbc = new java.awt.GridBagConstraints();
        gbc.insets = new java.awt.Insets(4, 1, 0, 0);
        add(kartu, gbc);
    }

    private JPanel buatKepala() {
        JPanel kepala = new JPanel(new BorderLayout());
        kepala.setOpaque(false);

        JPanel baris = new JPanel();
        baris.setOpaque(false);
        baris.setLayout(new BoxLayout(baris, BoxLayout.X_AXIS));
        baris.setBorder(BorderFactory.createEmptyBorder(23, 25, 17, 25));

        PanelBulat lambang = new PanelBulat(10, Tema.AKSEN, null);
        lambang.setLayout(new BorderLayout());
        lambang.setPreferredSize(new Dimension(36, 36));
        lambang.setMinimumSize(new Dimension(36, 36));
        lambang.setMaximumSize(new Dimension(36, 36));
        JLabel ikon = new JLabel(Ikon.LOGO.ikon(22, Color.WHITE, 2.4f));
        ikon.setHorizontalAlignment(JLabel.CENTER);
        lambang.add(ikon, BorderLayout.CENTER);

        JPanel teks = new JPanel();
        teks.setOpaque(false);
        teks.setLayout(new BoxLayout(teks, BoxLayout.Y_AXIS));
        JLabel judul = new JLabel("SIKASIR-STOK");
        judul.setFont(Tema.huruf(Font.BOLD, Tema.HURUF_JUDUL_KARTU));
        judul.setForeground(Tema.TEKS);
        JLabel sub = new JLabel("Aplikasi Kasir & Manajemen Stok Offline-First");
        sub.setFont(Tema.huruf(Font.PLAIN, Tema.HURUF_SUBJUDUL));
        sub.setForeground(Tema.TEKS_LEMBUT);
        teks.add(judul);
        teks.add(sub);

        baris.add(lambang);
        baris.add(Box.createHorizontalStrut(14));
        baris.add(teks);

        kepala.add(baris, BorderLayout.CENTER);
        kepala.add(pemisah(), BorderLayout.SOUTH);
        return kepala;
    }

    private JComponent pemisah() {
        JPanel garis = new JPanel();
        garis.setBackground(new Color(0xEEF0F3));
        garis.setPreferredSize(new Dimension(0, 1));
        garis.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        return garis;
    }

    private JPanel buatBadan() {
        JPanel badan = new JPanel();
        badan.setOpaque(false);
        badan.setLayout(new BoxLayout(badan, BoxLayout.Y_AXIS));
        badan.setBorder(BorderFactory.createEmptyBorder(17, 25, 16, 25));

        badan.add(buatSegmen());
        badan.add(Box.createVerticalStrut(9));

        formKasir = buatFormKasir();
        formPemilik = buatFormPemilik();
        isiForm.setOpaque(false);
        isiForm.setAlignmentX(LEFT_ALIGNMENT);
        isiForm.add(formKasir, "kasir");
        isiForm.add(formPemilik, "pemilik");
        badan.add(isiForm);
        aturTinggiForm();

        badan.add(Box.createVerticalStrut(9));
        badan.add(buatBarisIngat());
        badan.add(Box.createVerticalGlue());
        panelGalat.setOpaque(false);
        panelGalat.setAlignmentX(LEFT_ALIGNMENT);
        panelGalat.setPreferredSize(new Dimension(0, 0));
        panelGalat.setMaximumSize(new Dimension(Integer.MAX_VALUE, 0));
        labelGalat.setFont(Tema.huruf(Font.PLAIN, 9.5f));
        labelGalat.setForeground(Tema.BAHAYA);
        panelGalat.add(labelGalat, BorderLayout.CENTER);
        badan.add(panelGalat);

        tombolMasuk = new TombolBulat("MASUK", Ikon.MASUK.ikon(17, Color.WHITE),
                Tema.AKSEN, Color.WHITE, null, 11, 45, 11f, 0.10f);
        tombolMasuk.selebarInduk();
        tombolMasuk.addActionListener(e -> prosesMasuk());
        badan.add(tombolMasuk);
        return badan;
    }

    private JPanel buatSegmen() {
        PanelBulat wadah = new PanelBulat(12, Tema.LATAR_MASUK, Tema.GARIS);
        wadah.setLayout(new BorderLayout());
        wadah.setBorder(BorderFactory.createEmptyBorder(5, 3, 5, 3));
        wadah.setAlignmentX(LEFT_ALIGNMENT);
        wadah.setPreferredSize(new Dimension(0, 45));
        wadah.setMaximumSize(new Dimension(Integer.MAX_VALUE, 45));

        JPanel dua = new JPanel(new GridLayout(1, 2, 0, 0));
        dua.setOpaque(false);
        tabKasir = new TombolBulat("Kasir", Ikon.PENGGUNA.ikon(14, Color.WHITE),
                Tema.AKSEN, Color.WHITE, null, 9, 35, 10f, 0f);
        tabPemilik = new TombolBulat("Owner (Pemilik)", Ikon.PERISAI_CENTANG.ikon(14, Tema.TEKS),
                null, Tema.TEKS, null, 9, 35, 10f, 0f);
        tabKasir.addActionListener(e -> pilihPeran(false));
        tabPemilik.addActionListener(e -> pilihPeran(true));
        dua.add(tabKasir);
        dua.add(tabPemilik);
        wadah.add(dua, BorderLayout.CENTER);
        return wadah;
    }

    private JPanel buatFormKasir() {
        JPanel form = formTumpuk();
        tambahIsian(form, "Username / ID Kasir", usernameKasir, 12);
        tambahIsian(form, "PIN 6 Digit", pinKasir, 0);
        pasangTombolMasukSaatEnter(usernameKasir, pinKasir);
        return form;
    }

    private JPanel buatFormPemilik() {
        JPanel form = formTumpuk();
        tambahIsian(form, "Username / ID Pemilik", usernamePemilik, 12);
        tambahIsian(form, "Password", sandiPemilik, 12);
        tambahIsian(form, "PIN (konfirmasi)", pinPemilik, 0);
        pasangTombolMasukSaatEnter(usernamePemilik, sandiPemilik, pinPemilik);
        return form;
    }

    private JPanel formTumpuk() {
        JPanel form = new JPanel(new java.awt.GridBagLayout());
        form.setOpaque(false);
        form.setAlignmentX(LEFT_ALIGNMENT);
        return form;
    }

    /** Satu kelompok isian: label di atas, kolom di bawah, jarak vertikal terkontrol. */
    private void tambahIsian(JPanel form, String label, KolomTeks kolom, int jarakBawah) {
        int baris = form.getComponentCount();
        java.awt.GridBagConstraints isi = new java.awt.GridBagConstraints();
        isi.gridx = 0;
        isi.weightx = 1;
        isi.fill = java.awt.GridBagConstraints.HORIZONTAL;
        isi.anchor = java.awt.GridBagConstraints.WEST;

        isi.gridy = baris;
        isi.insets = new Insets(0, 0, 4, 0);
        form.add(labelIsian(label), isi);

        isi.gridy = baris + 1;
        isi.insets = new Insets(0, 0, jarakBawah, 0);
        form.add(kolom, isi);
    }

    private JLabel labelIsian(String teks) {
        JLabel label = new JLabel(teks);
        label.setFont(Tema.huruf(Font.BOLD, Tema.HURUF_LABEL));
        label.setForeground(Tema.TEKS);
        label.setAlignmentX(LEFT_ALIGNMENT);
        // Label harus mengisi lebar form agar teks menempel kiri (BoxLayout memusatkan
        // komponen yang lebar maksimumnya lebih kecil dari wadah).
        label.setMaximumSize(new Dimension(Integer.MAX_VALUE, label.getPreferredSize().height));
        return label;
    }

    private void pasangTombolMasukSaatEnter(KolomTeks... kolom) {
        for (KolomTeks k : kolom) {
            k.komponen().addKeyListener(new KeyAdapter() {
                @Override
                public void keyPressed(KeyEvent e) {
                    if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                        prosesMasuk();
                    }
                }
            });
        }
    }

    private JPanel buatBarisIngat() {
        JPanel baris = new JPanel(new BorderLayout());
        baris.setOpaque(false);
        baris.setAlignmentX(LEFT_ALIGNMENT);
        baris.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));

        ingat.setOpaque(false);
        ingat.setFont(Tema.huruf(Font.PLAIN, 10.5f));
        ingat.setForeground(Tema.TEKS);
        ingat.setFocusPainted(false);

        JButton bantuan = new JButton("Bantuan akses");
        bantuan.setFont(Tema.huruf(Font.BOLD, 9.5f));
        bantuan.setForeground(Tema.AKSEN);
        bantuan.setContentAreaFilled(false);
        bantuan.setBorderPainted(false);
        bantuan.setFocusPainted(false);
        bantuan.setMargin(new Insets(0, 0, 0, 0));
        bantuan.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 4));
        bantuan.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        bantuan.addActionListener(e -> tampilkanBantuanAkses());

        baris.add(ingat, BorderLayout.WEST);
        baris.add(bantuan, BorderLayout.EAST);
        return baris;
    }

    private JPanel buatKaki() {
        JPanel kaki = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Tema.PERMUKAAN_LEMBUT);
                g2.fill(new RoundRectangle2D.Double(0, -20, getWidth(), getHeight() + 20, 16, 16));
                g2.setColor(new Color(0xEDEFF2));
                g2.drawLine(0, 0, getWidth(), 0);
                g2.dispose();
            }
        };
        kaki.setOpaque(false);
        kaki.setPreferredSize(new Dimension(0, 40));
        kaki.setBorder(BorderFactory.createEmptyBorder(0, 25, 0, 25));

        JLabel versi = new JLabel("SIKASIR-STOK v1.0.0");
        versi.setFont(Tema.huruf(Font.BOLD, Tema.HURUF_KAKI));
        versi.setForeground(Tema.TEKS_LEMBUT);

        labelPrinter = new JLabel(Ikon.PRINTER.ikon(14, Tema.TEKS_LEMBUT));
        labelPrinter.setText("Memeriksa printer…");
        labelPrinter.setFont(Tema.huruf(Font.BOLD, 8.5f));
        labelPrinter.setForeground(Tema.TEKS_LEMBUT);
        labelPrinter.setHorizontalAlignment(JLabel.RIGHT);
        labelPrinter.setIconTextGap(6);

        kaki.add(versi, BorderLayout.WEST);
        kaki.add(labelPrinter, BorderLayout.EAST);
        return kaki;
    }

    // ------------------------------------------------------------------ perilaku

    private void isiAwal(String usernameAwal) {
        if (usernameAwal != null && !usernameAwal.isBlank()) {
            usernameKasir.isiTeks(usernameAwal);
            usernamePemilik.isiTeks(usernameAwal);
            ingat.setSelected(true);
        }
        usernameKasir.fokuskan();
    }

    private void pilihPeran(boolean pemilik) {
        modePemilik = pemilik;
        kartuForm.show(isiForm, pemilik ? "pemilik" : "kasir");
        aturTinggiForm();
        gayaTab();
        tampilGalat(null);
        if (pemilik) {
            usernamePemilik.fokuskan();
        } else {
            usernameKasir.fokuskan();
        }
    }

    private void aturTinggiForm() {
        JPanel aktif = modePemilik ? formPemilik : formKasir;
        int tinggi = aktif.getPreferredSize().height;
        isiForm.setPreferredSize(new Dimension(0, tinggi));
        isiForm.setMaximumSize(new Dimension(Integer.MAX_VALUE, tinggi));
        int tambahan = formPemilik.getPreferredSize().height - formKasir.getPreferredSize().height;
        kartu.setPreferredSize(new Dimension(LEBAR_KARTU, TINGGI_KARTU + (modePemilik ? tambahan : 0)));
        revalidate();
        repaint();
    }

    private void gayaTab() {
        tabKasir.setIsi(modePemilik ? null : Tema.AKSEN);
        tabKasir.setForeground(modePemilik ? Tema.TEKS : Color.WHITE);
        tabKasir.setIcon(Ikon.PENGGUNA.ikon(14, modePemilik ? Tema.TEKS : Color.WHITE));

        tabPemilik.setIsi(modePemilik ? Tema.AKSEN : null);
        tabPemilik.setForeground(modePemilik ? Color.WHITE : Tema.TEKS);
        tabPemilik.setIcon(Ikon.PERISAI_CENTANG.ikon(14, modePemilik ? Color.WHITE : Tema.TEKS));
    }

    private void prosesMasuk() {
        String username = (modePemilik ? usernamePemilik : usernameKasir).ambilTeks().trim();
        String pin = (modePemilik ? pinPemilik : pinKasir).ambilTeks();
        String sandi = modePemilik ? sandiPemilik.ambilTeks() : null;

        if (username.isEmpty()) {
            tampilGalat("Username wajib diisi.");
            return;
        }
        if (pin.isEmpty() || (modePemilik && sandi.isEmpty())) {
            tampilGalat(modePemilik
                    ? "Lengkapi kata sandi dan PIN terlebih dahulu."
                    : "Lengkapi PIN 6 digit terlebih dahulu.");
            return;
        }

        final boolean pemilik = modePemilik;
        final boolean diingat = ingat.isSelected();
        setSibuk(true);
        tampilGalat(null);

        new SwingWorker<AuthService.HasilLogin, Void>() {
            @Override
            protected AuthService.HasilLogin doInBackground() {
                char[] pinArray = pin.toCharArray();
                char[] sandiArray = sandi == null ? null : sandi.toCharArray();
                try {
                    AuthService.HasilLogin hasil = pemilik
                            ? konteks.auth().masukPemilik(username, sandiArray, pinArray)
                            : konteks.auth().masukKasir(username, pinArray);
                    // Simpan/bersihkan username hanya setelah login benar-benar berhasil.
                    if (hasil.berhasil()) {
                        if (diingat) {
                            konteks.preferensi().simpanUsername(username);
                        } else {
                            konteks.preferensi().hapusUsername();
                        }
                    }
                    return hasil;
                } finally {
                    Arrays.fill(pinArray, '\0');
                    if (sandiArray != null) {
                        Arrays.fill(sandiArray, '\0');
                    }
                }
            }

            @Override
            protected void done() {
                setSibuk(false);
                try {
                    AuthService.HasilLogin hasil = get();
                    if (hasil.berhasil()) {
                        kosongkanSandi();
                        saatMasuk.accept(hasil.pengguna());
                    } else {
                        tampilGalat(hasil.pesan());
                        if (pemilik) {
                            pinPemilik.fokuskan();
                        } else {
                            pinKasir.fokuskan();
                        }
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    tampilGalat("Login dibatalkan.");
                } catch (ExecutionException e) {
                    LOG.severe("Gagal memproses login: " + e.getCause());
                    tampilGalat("Terjadi gangguan saat memproses login. Silakan coba lagi.");
                }
            }
        }.execute();
    }

    private void setSibuk(boolean sibuk) {
        tombolMasuk.setEnabled(!sibuk);
        tombolMasuk.setText(sibuk ? "MEMPROSES…" : "MASUK");
        tabKasir.setEnabled(!sibuk);
        tabPemilik.setEnabled(!sibuk);
    }

    private void kosongkanSandi() {
        pinKasir.kosongkan();
        sandiPemilik.kosongkan();
        pinPemilik.kosongkan();
    }

    private void tampilGalat(String pesan) {
        boolean ada = pesan != null && !pesan.isBlank();
        labelGalat.setText(ada ? pesan : "");
        panelGalat.setVisible(ada);
        int tinggi = ada ? 18 : 0;
        panelGalat.setPreferredSize(new Dimension(0, tinggi));
        panelGalat.setMaximumSize(new Dimension(Integer.MAX_VALUE, tinggi));
        panelGalat.revalidate();
        revalidate();
        repaint();
    }

    private void tampilkanBantuanAkses() {
        JOptionPane.showMessageDialog(this,
                "Lupa kata sandi atau PIN?\n"
                        + "Hubungi pemilik kantin untuk reset kredensial.\n"
                        + "Reset hanya dapat dilakukan pemilik lewat menu Kelola Pengguna.",
                "Bantuan akses", JOptionPane.INFORMATION_MESSAGE);
    }

    private void deteksiPrinter() {
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() {
                PrintService bawaan = PrintServiceLookup.lookupDefaultPrintService();
                if (bawaan != null) {
                    return bawaan.getName();
                }
                PrintService[] semua = PrintServiceLookup.lookupPrintServices(null, null);
                return semua.length == 0 ? null : semua[0].getName();
            }

            @Override
            protected void done() {
                try {
                    String nama = get();
                    labelPrinter.setText(nama == null ? "Printer tidak terdeteksi" : nama);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    labelPrinter.setText("Printer tidak terdeteksi");
                } catch (ExecutionException e) {
                    LOG.warning("Deteksi printer gagal: " + e.getCause());
                    labelPrinter.setText("Printer tidak terdeteksi");
                }
            }
        }.execute();
    }

    // ------------------------------------------------------------------ latar grid

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setColor(Tema.LATAR_MASUK);
        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.setColor(Tema.GARIS_GRID);
        for (double x = 6.25; x < getWidth(); x += JARAK_GRID) {
            int xi = (int) Math.round(x);
            g2.drawLine(xi, 0, xi, getHeight());
        }
        for (double y = 6.25; y < getHeight(); y += JARAK_GRID) {
            int yi = (int) Math.round(y);
            g2.drawLine(0, yi, getWidth(), yi);
        }
        g2.dispose();
    }
}
