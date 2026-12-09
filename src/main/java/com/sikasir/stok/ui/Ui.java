package com.sikasir.stok.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.LayoutManager;
import java.text.NumberFormat;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;

import com.sikasir.stok.util.FormatUang;

/** Kumpulan pembentuk komponen kecil yang dipakai seluruh layar F4.2. */
public final class Ui {

    private static final Locale LOCALE_ID = Locale.forLanguageTag("id-ID");

    private Ui() {
        // kelas utilitas — tidak diinstansiasi
    }

    /** Label dengan huruf tema. */
    public static JLabel label(String teks, boolean tebal, float ukuran, Color warna) {
        JLabel l = new JLabel(teks);
        l.setFont(Tema.huruf(tebal ? Font.BOLD : Font.PLAIN, ukuran));
        l.setForeground(warna);
        return l;
    }

    /** Label kapital dengan jarak huruf (kicker layar / label seksi). */
    public static JLabel kicker(String teks, Color warna) {
        JLabel l = new JLabel(teks.toUpperCase(LOCALE_ID));
        l.setFont(Tema.hurufBerspasi(Font.BOLD, Tema.HURUF_SEKSI, 0.14f));
        l.setForeground(warna);
        return l;
    }

    /** Panel transparan dengan layout tertentu. */
    public static JPanel transparan(LayoutManager layout) {
        JPanel p = new JPanel(layout);
        p.setOpaque(false);
        return p;
    }

    /**
     * Ratakan seluruh anak wadah {@link BoxLayout} vertikal ke kiri.
     *
     * <p>BoxLayout menghitung titik rata dari gabungan alignment semua anak; satu anak yang
     * masih memakai alignment tengah (mis. strut atau kolom isian) membuat label ikut bergeser
     * ke tengah. Dipanggil sebelum wadah dipasang agar judul dan label form selalu rata kiri.
     */
    public static void rataKiri(java.awt.Container wadah) {
        for (Component anak : wadah.getComponents()) {
            if (anak instanceof javax.swing.JComponent komponen) {
                komponen.setAlignmentX(Component.LEFT_ALIGNMENT);
            }
        }
    }

    /** Deretan komponen horizontal (BoxLayout X) tanpa latar. */
    public static JPanel baris(Component... anak) {
        JPanel p = transparan(null);
        p.setLayout(new BoxLayout(p, BoxLayout.X_AXIS));
        for (Component c : anak) {
            p.add(c);
        }
        return p;
    }

    /** Kartu permukaan putih radius 14 dengan padding seragam. */
    public static PanelBulat kartu(int padding) {
        PanelBulat kartu = new PanelBulat(14, Tema.PERMUKAAN, Tema.GARIS_KARTU);
        kartu.setLayout(new BorderLayout());
        kartu.setBorder(BorderFactory.createEmptyBorder(Tema.skala(padding), Tema.skala(padding),
                Tema.skala(padding), Tema.skala(padding)));
        return kartu;
    }

    /** Bungkus chip agar tinggi pil tetap kecil dan rata tengah vertikal di dalam sel tabel. */
    public static JPanel selChip(Chip chip) {
        JPanel wadah = new JPanel(null) {
            @Override
            public void doLayout() {
                Dimension d = chip.getPreferredSize();
                chip.setBounds(Tema.skala(8), Math.max(0, (getHeight() - d.height) / 2),
                        d.width, d.height);
            }
        };
        wadah.setOpaque(false);
        wadah.add(chip);
        return wadah;
    }

    /** Bungkus tombol kecil rata kanan &amp; tengah vertikal di dalam sel tabel. */
    public static JPanel selKanan(JComponent komponen) {
        JPanel wadah = new JPanel(null) {
            @Override
            public void doLayout() {
                Dimension d = komponen.getPreferredSize();
                komponen.setBounds(Math.max(0, getWidth() - d.width - Tema.skala(8)),
                        Math.max(0, (getHeight() - d.height) / 2), d.width, d.height);
            }
        };
        wadah.setOpaque(false);
        wadah.add(komponen);
        return wadah;
    }

    /**
     * Kepala layar: kicker kecil, judul besar, dan deretan aksi di kanan.
     * Dipakai seluruh layar kasir agar tinggi &amp; jarak judul konsisten dengan foto.
     */
    public static JPanel judulLayar(String teksKicker, String judul, JComponent aksi) {
        JPanel kiri = transparan(null);
        kiri.setLayout(new BoxLayout(kiri, BoxLayout.Y_AXIS));
        JLabel atas = kicker(teksKicker, Tema.TEKS_REDUP);
        JLabel bawah = label(judul, true, 18.75f, Tema.TEKS);
        bawah.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
        kiri.add(atas);
        kiri.add(bawah);

        JPanel p = transparan(new BorderLayout());
        p.add(kiri, BorderLayout.WEST);
        if (aksi != null) {
            JPanel kanan = transparan(null);
            kanan.setLayout(new BoxLayout(kanan, BoxLayout.X_AXIS));
            kanan.add(aksi);
            kanan.setAlignmentY(Component.CENTER_ALIGNMENT);
            JPanel bungkus = transparan(new BorderLayout());
            // Aksi menempel di tepi kanan namun tetap sejajar tengah terhadap blok judul.
            bungkus.add(kanan, BorderLayout.EAST);
            bungkus.setBorder(BorderFactory.createEmptyBorder(Tema.skala(5), 0, 0, 0));
            p.add(bungkus, BorderLayout.EAST);
        }
        return p;
    }

    /** Scroll vertikal polos (tanpa garis, latar transparan untuk GridLayout konten). */
    public static JScrollPane gulung(Component isi) {
        JScrollPane scroll = new JScrollPane(isi);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        // Foto acuan selalu menampilkan batang gulir tipis di tepi kanan.
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        scroll.getVerticalScrollBar().setUnitIncrement(Tema.skala(26));
        return scroll;
    }

    /** Panel berlatar warna dengan sudut bawah membulat (kaki tabel di dalam kartu). */
    public static JPanel panelBawahBulat(int radius, Color isi) {
        JPanel panel = new JPanel() {
            @Override
            protected void paintComponent(java.awt.Graphics g) {
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                        java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(isi);
                int r = Math.max(1, Tema.skala(radius));
                // Lengkungan atas berada di luar bidang lukis → hanya sudut bawah yang membulat.
                g2.fillRoundRect(0, -r, getWidth(), getHeight() + r, r * 2, r * 2);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        panel.setOpaque(false);
        return panel;
    }

    /** Bungkus konten agar tetap setinggi konten (tidak mulur mengisi viewport scroll). */
    public static JPanel bungkusAtas(Component isi) {
        JPanel bungkus = transparan(new BorderLayout());
        bungkus.add(isi, BorderLayout.NORTH);
        return bungkus;
    }

    /** Gaya dasar tabel: tanpa grid, garis bawah baris tipis, tinggi baris lega. */
    public static void gayaTabel(JTable tabel, int tinggiBaris) {
        tabel.setFont(Tema.huruf(Font.PLAIN, 10.25f));
        tabel.setForeground(Tema.TEKS);
        tabel.setBackground(Tema.PERMUKAAN);
        tabel.setRowHeight(Tema.skala(tinggiBaris));
        tabel.setShowGrid(false);
        tabel.setShowHorizontalLines(false);
        tabel.setShowVerticalLines(false);
        tabel.setIntercellSpacing(new Dimension(0, 0));
        tabel.setSelectionBackground(Tema.BIRU_LEMBUT);
        tabel.setSelectionForeground(Tema.TEKS);
        tabel.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabel.setFillsViewportHeight(true);
        tabel.setAutoCreateRowSorter(false);
        tabel.getTableHeader().setFont(Tema.huruf(Font.BOLD, 10.25f));
        tabel.getTableHeader().setForeground(Tema.TEKS_REDUP);
        tabel.getTableHeader().setBackground(Tema.PERMUKAAN);
        tabel.getTableHeader().setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.GARIS));
        tabel.getTableHeader().setPreferredSize(new Dimension(0, Tema.skala(36)));
        tabel.getTableHeader().setReorderingAllowed(false);
        tabel.getTableHeader().setDefaultRenderer(new RendererHeader());
        tabel.setDefaultRenderer(Object.class, new RendererBaris());
        tabel.setDefaultRenderer(Number.class, new RendererAngka());
    }

    /** Kepala kolom rata kiri, tanpa pemisah vertikal bawaan FlatLaf. */
    public static class RendererHeader extends DefaultTableCellRenderer {

        private final int perataan;
        private final int jarakKiri;
        private final int jarakKanan;
        private final float ukuran;
        private final Color latar;

        public RendererHeader() {
            this(SwingConstants.LEFT);
        }

        public RendererHeader(int perataan) {
            this(perataan, 14, 8);
        }

        /** Padding kiri/kanan khusus tabel yang memakai jarak foto (mis. Inventaris 6 px). */
        public RendererHeader(int perataan, int jarakKiri, int jarakKanan) {
            this(perataan, jarakKiri, jarakKanan, 9.5f, Tema.PERMUKAAN);
        }

        /** Varian lengkap: ukuran huruf & warna latar kepala tabel. */
        public RendererHeader(int perataan, int jarakKiri, int jarakKanan, float ukuran,
                              Color latar) {
            this.perataan = perataan;
            this.jarakKiri = jarakKiri;
            this.jarakKanan = jarakKanan;
            this.ukuran = ukuran;
            this.latar = latar;
            setOpaque(true);
            setBackground(latar);
            setForeground(Tema.TEKS_REDUP);
            setFont(Tema.huruf(Font.BOLD, ukuran));
            setHorizontalAlignment(perataan);
        }

        @Override
        public Component getTableCellRendererComponent(JTable tabel, Object nilai, boolean dipilih,
                                                       boolean fokus, int baris, int kolom) {
            super.getTableCellRendererComponent(tabel, nilai, dipilih, fokus, baris, kolom);
            setBackground(latar);
            setForeground(Tema.TEKS_REDUP);
            setFont(Tema.huruf(Font.BOLD, ukuran));
            setHorizontalAlignment(perataan);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.GARIS),
                    BorderFactory.createEmptyBorder(0, Tema.skala(jarakKiri), 0,
                            Tema.skala(jarakKanan))));
            return this;
        }
    }

    /** Kepala kolom angka rata kanan (foto: Harga, HPP, Stok, Subtotal). */
    public static void rataKananHeader(JTable tabel, int... kolom) {
        for (int k : kolom) {
            tabel.getColumnModel().getColumn(k).setHeaderRenderer(
                    new RendererHeader(SwingConstants.RIGHT));
        }
    }

    /** Renderer default: padding kiri + garis pemisah baris tipis. */
    public static class RendererBaris extends DefaultTableCellRenderer {

        private final int jarakKiri;
        private final int jarakKanan;

        public RendererBaris() {
            this(14, 10);
        }

        /** Padding sel khusus tabel yang memakai jarak foto (mis. Inventaris 6 px). */
        public RendererBaris(int jarakKiri, int jarakKanan) {
            this.jarakKiri = jarakKiri;
            this.jarakKanan = jarakKanan;
            setOpaque(true);
            setBorder(BorderFactory.createEmptyBorder(0, Tema.skala(jarakKiri), 0,
                    Tema.skala(jarakKanan)));
        }

        @Override
        public Component getTableCellRendererComponent(JTable tabel, Object nilai, boolean dipilih,
                                                       boolean fokus, int baris, int kolom) {
            Component c = super.getTableCellRendererComponent(tabel, nilai, dipilih, fokus, baris, kolom);
            if (!dipilih) {
                c.setBackground(Tema.PERMUKAAN);
            }
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.GARIS_TABEL),
                    BorderFactory.createEmptyBorder(0, Tema.skala(jarakKiri), 0,
                            Tema.skala(jarakKanan))));
            return c;
        }
    }

    /**
     * Kaki tabel berpaginasi gaya foto pemilik: info jumlah di kiri, tombol
     * Sebelumnya / nomor halaman / Berikutnya di kanan. Latar lembut bersudut bawah.
     */
    public static JPanel kakiTabel(String info, int halaman, int totalHalaman,
                                   java.util.function.IntConsumer pindah) {
        JPanel kaki = panelBawahBulat(12, Tema.PERMUKAAN_LEMBUT);
        kaki.setLayout(new BorderLayout());
        kaki.setBorder(BorderFactory.createEmptyBorder(Tema.skala(6), Tema.skala(18),
                Tema.skala(6), Tema.skala(14)));

        JPanel kiri = transparan(new BorderLayout());
        kiri.add(label(info, false, 8.75f, Tema.TEKS_REDUP), BorderLayout.WEST);

        JPanel kanan = transparan(null);
        kanan.setLayout(new BoxLayout(kanan, BoxLayout.X_AXIS));
        JButton sebelumnya = tombolHalaman("‹  Sebelumnya", false);
        sebelumnya.setEnabled(halaman > 0);
        sebelumnya.addActionListener(e -> {
            if (halaman > 0) {
                pindah.accept(halaman - 1);
            }
        });
        JButton berikutnya = tombolHalaman("Berikutnya  ›", false);
        berikutnya.setEnabled(halaman + 1 < totalHalaman);
        berikutnya.addActionListener(e -> {
            if (halaman + 1 < totalHalaman) {
                pindah.accept(halaman + 1);
            }
        });
        kanan.add(sebelumnya);
        kanan.add(Box.createHorizontalStrut(Tema.skala(6)));
        for (int i = 0; i < totalHalaman; i++) {
            boolean aktif = i == halaman;
            JButton nomor = tombolHalaman(String.valueOf(i + 1), aktif);
            final int tujuan = i;
            nomor.addActionListener(e -> pindah.accept(tujuan));
            kanan.add(nomor);
            if (i < totalHalaman - 1) {
                kanan.add(Box.createHorizontalStrut(Tema.skala(6)));
            }
        }
        kanan.add(Box.createHorizontalStrut(Tema.skala(6)));
        kanan.add(berikutnya);
        kaki.add(kiri, BorderLayout.WEST);
        kaki.add(kanan, BorderLayout.EAST);
        return kaki;
    }

    private static JButton tombolHalaman(String teks, boolean aktif) {
        JButton tombol = new JButton(teks) {
            @Override
            protected void paintComponent(java.awt.Graphics g) {
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                        java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fill(new java.awt.geom.RoundRectangle2D.Double(0, 0, getWidth(), getHeight(),
                        Tema.skala(7), Tema.skala(7)));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        tombol.setFont(Tema.huruf(aktif ? Font.BOLD : Font.PLAIN, 8.75f));
        tombol.setForeground(aktif ? Color.WHITE : Tema.TEKS_LEMBUT);
        tombol.setBackground(aktif ? Tema.AKSEN : Tema.PERMUKAAN);
        tombol.setFocusPainted(false);
        tombol.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(aktif ? Tema.AKSEN : Tema.GARIS, 1, true),
                BorderFactory.createEmptyBorder(Tema.skala(2), Tema.skala(9),
                        Tema.skala(2), Tema.skala(9))));
        tombol.setContentAreaFilled(false);
        tombol.setOpaque(false);
        tombol.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        int tinggi = Tema.skala(24);
        tombol.setPreferredSize(new Dimension(tombol.getPreferredSize().width, tinggi));
        tombol.setMaximumSize(new Dimension(tombol.getPreferredSize().width, tinggi));
        tombol.setMinimumSize(new Dimension(tombol.getPreferredSize().width, tinggi));
        return tombol;
    }

    /** Renderer angka rata kanan. */
    public static class RendererAngka extends RendererBaris {

        private final float ukuran;

        public RendererAngka() {
            this(14, 10);
        }

        public RendererAngka(int jarakKiri, int jarakKanan) {
            this(jarakKiri, jarakKanan, 10.25f);
        }

        public RendererAngka(int jarakKiri, int jarakKanan, float ukuran) {
            super(jarakKiri, jarakKanan);
            this.ukuran = ukuran;
        }

        @Override
        public Component getTableCellRendererComponent(JTable tabel, Object nilai, boolean dipilih,
                                                       boolean fokus, int baris, int kolom) {
            Component c = super.getTableCellRendererComponent(tabel, nilai, dipilih, fokus, baris, kolom);
            setHorizontalAlignment(SwingConstants.RIGHT);
            setFont(Tema.huruf(Font.BOLD, ukuran));
            return c;
        }
    }

    /** Parse isian rupiah pengguna ("Rp 12.000", "12000") menjadi sen; kosong/tidak valid = null. */
    public static Long parseRupiah(String teks) {
        if (teks == null) {
            return null;
        }
        String angka = teks.replaceAll("[^0-9]", "");
        if (angka.isEmpty()) {
            return null;
        }
        try {
            long rupiah = Long.parseLong(angka);
            if (rupiah > Long.MAX_VALUE / 100) {
                return null;
            }
            return rupiah * 100;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Angka rupiah tanpa awalan "Rp" untuk isian (mis. 6000000 sen -> "60.000"). */    public static String angkaRupiah(long sen) {
        boolean negatif = sen < 0;
        long abs = Math.abs(sen);
        long rupiah = abs / 100;
        long sisa = abs % 100;
        NumberFormat format = NumberFormat.getInstance(LOCALE_ID);
        String teks = format.format(rupiah);
        if (sisa != 0) {
            teks += String.format(LOCALE_ID, ",%02d", sisa);
        }
        return negatif ? "-" + teks : teks;
    }

    /** Format uang tampilan, mis. "Rp 12.000". */
    public static String rupiah(long sen) {
        return FormatUang.format(sen);
    }

    /** "#TRX-0048" dari id penjualan (zero-pad 4 digit). */
    public static String nomorTrx(long id) {
        return String.format("#TRX-%04d", id);
    }

    /** Warna hex "#RRGGBB" aman; input tidak valid memakai cadangan. */
    public static Color dariHex(String hex, Color cadangan) {
        if (hex == null) {
            return cadangan;
        }
        try {
            return Color.decode(hex.trim());
        } catch (NumberFormatException e) {
            return cadangan;
        }
    }

    /** Potong teks panjang dengan elipsis. */
    public static String potong(String teks, int maks) {
        if (teks == null) {
            return "";
        }
        return teks.length() <= maks ? teks : teks.substring(0, Math.max(0, maks - 1)) + "…";
    }

    /** Panel kecil sebagai pengisi jarak vertikal. */
    public static Component jarak(int px) {
        return Box.createVerticalStrut(Tema.skala(px));
    }

    /** Panel bulat berisi JTextField, dipakai baris isian formulir. */
    public static JPanel bidangBulat(JTextField isian, int tinggi, int radius) {
        PanelBulat kotak = new PanelBulat(radius, Tema.PERMUKAAN, Tema.GARIS);
        kotak.setLayout(new BorderLayout());
        kotak.setBorder(BorderFactory.createEmptyBorder(Tema.skala(6), Tema.skala(12),
                Tema.skala(6), Tema.skala(10)));
        isian.setOpaque(false);
        isian.setBorder(BorderFactory.createEmptyBorder());
        isian.setFont(Tema.huruf(Font.PLAIN, 9.75f));
        isian.setForeground(Tema.TEKS);
        kotak.add(isian, BorderLayout.CENTER);
        kotak.setPreferredSize(new Dimension(0, Tema.skala(tinggi)));
        return kotak;
    }

    /** Panel bulat berisi JComboBox tanpa panah (gaya formulir foto acuan). */
    public static JPanel bidangPilihan(JComboBox<String> combo, int tinggi, int radius) {
        PanelBulat kotak = new PanelBulat(radius, Tema.PERMUKAAN, Tema.GARIS);
        kotak.setLayout(new BorderLayout());
        kotak.setBorder(BorderFactory.createEmptyBorder(Tema.skala(5), Tema.skala(12),
                Tema.skala(5), Tema.skala(8)));
        combo.setOpaque(false);
        combo.setBorder(BorderFactory.createEmptyBorder());
        combo.setFont(Tema.huruf(Font.PLAIN, 9.75f));
        combo.setForeground(Tema.TEKS);
        sembunyikanPanahPilihan(combo);
        kotak.add(combo, BorderLayout.CENTER);
        kotak.setPreferredSize(new Dimension(0, Tema.skala(tinggi)));
        return kotak;
    }

    /** Sembunyikan panah dropdown pada JComboBox tanpa mengubah gaya FlatLaf lain. */
    private static void sembunyikanPanahPilihan(JComboBox<String> combo) {
        if (!(combo.getUI() instanceof com.formdev.flatlaf.ui.FlatComboBoxUI)) {
            return;
        }
        combo.setUI(new com.formdev.flatlaf.ui.FlatComboBoxUI() {
            @Override
            protected javax.swing.JButton createArrowButton() {
                javax.swing.JButton tombol = super.createArrowButton();
                tombol.setPreferredSize(new Dimension(0, 0));
                tombol.setMinimumSize(new Dimension(0, 0));
                tombol.setMaximumSize(new Dimension(0, 0));
                tombol.setVisible(false);
                return tombol;
            }
        });
    }
}
