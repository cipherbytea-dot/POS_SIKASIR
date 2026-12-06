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
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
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

    /**
     * Kepala layar: kicker kecil, judul besar, dan deretan aksi di kanan.
     * Dipakai seluruh layar kasir agar tinggi &amp; jarak judul konsisten dengan foto.
     */
    public static JPanel judulLayar(String teksKicker, String judul, JComponent aksi) {
        JPanel kiri = transparan(null);
        kiri.setLayout(new BoxLayout(kiri, BoxLayout.Y_AXIS));
        JLabel atas = kicker(teksKicker, Tema.TEKS_REDUP);
        JLabel bawah = label(judul, true, 21f, Tema.TEKS);
        bawah.setBorder(BorderFactory.createEmptyBorder(Tema.skala(3), 0, 0, 0));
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
            bungkus.setBorder(BorderFactory.createEmptyBorder(Tema.skala(8), 0, 0, 0));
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
        scroll.getVerticalScrollBar().setUnitIncrement(Tema.skala(26));
        return scroll;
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
        tabel.getTableHeader().setFont(Tema.huruf(Font.BOLD, 9.5f));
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

        public RendererHeader() {
            this(SwingConstants.LEFT);
        }

        public RendererHeader(int perataan) {
            this.perataan = perataan;
            setOpaque(true);
            setBackground(Tema.PERMUKAAN);
            setForeground(Tema.TEKS_REDUP);
            setFont(Tema.huruf(Font.BOLD, 9.5f));
            setHorizontalAlignment(perataan);
        }

        @Override
        public Component getTableCellRendererComponent(JTable tabel, Object nilai, boolean dipilih,
                                                       boolean fokus, int baris, int kolom) {
            super.getTableCellRendererComponent(tabel, nilai, dipilih, fokus, baris, kolom);
            setBackground(Tema.PERMUKAAN);
            setForeground(Tema.TEKS_REDUP);
            setFont(Tema.huruf(Font.BOLD, 9.5f));
            setHorizontalAlignment(perataan);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.GARIS),
                    BorderFactory.createEmptyBorder(0, Tema.skala(14), 0, Tema.skala(8))));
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
        public RendererBaris() {
            setOpaque(true);
            setBorder(BorderFactory.createEmptyBorder(0, Tema.skala(14), 0, Tema.skala(10)));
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
                    BorderFactory.createEmptyBorder(0, Tema.skala(14), 0, Tema.skala(10))));
            return c;
        }
    }

    /** Renderer angka rata kanan. */
    public static class RendererAngka extends RendererBaris {
        @Override
        public Component getTableCellRendererComponent(JTable tabel, Object nilai, boolean dipilih,
                                                       boolean fokus, int baris, int kolom) {
            Component c = super.getTableCellRendererComponent(tabel, nilai, dipilih, fokus, baris, kolom);
            setHorizontalAlignment(SwingConstants.RIGHT);
            setFont(Tema.huruf(Font.BOLD, 10.25f));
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

    /** Angka rupiah tanpa awalan "Rp" untuk isian (mis. 6000000 sen -> "60.000"). */
    public static String angkaRupiah(long sen) {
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
}
