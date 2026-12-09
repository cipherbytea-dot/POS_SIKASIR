package com.sikasir.stok.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;

import com.sikasir.stok.model.User;

/**
 * Sidebar per peran: MENU KASIR / MENU OWNER, item aktif biru lembut, kartu pengguna di bawah.
 */
public class BarSamping extends JPanel {

    private final Map<String, ItemMenu> daftarMenu = new LinkedHashMap<>();
    private String menuAktif = "Dashboard";

    public BarSamping(User pengguna, Consumer<String> saatPilih) {
        setOpaque(true);
        setBackground(Tema.LATAR_MASUK);
        setPreferredSize(new Dimension(Tema.skala(185), 0));
        setLayout(new BorderLayout());

        boolean pemilik = "PEMILIK".equals(pengguna.getRole());
        List<String[]> menu = pemilik
                ? List.of(new String[] {"Dashboard", "DASBOR"},
                        new String[] {"Laporan", "GRAFIK"},
                        new String[] {"Pengaturan", "GEAR"})
                : List.of(new String[] {"Dashboard", "DASBOR"},
                        new String[] {"POS Kasir", "KASIR"},
                        new String[] {"Master Data", "KOTAK"},
                        new String[] {"Pembelian", "TRUK"},
                        new String[] {"Stock Opname", "PAPAN_CENTANG"},
                        new String[] {"Tutup Kasir", "BRANKAS"});

        JPanel wadahMenu = new JPanel();
        wadahMenu.setOpaque(false);
        wadahMenu.setLayout(new BoxLayout(wadahMenu, BoxLayout.Y_AXIS));
        // Foto kasir posisinya 2 px lebih bawah dan 2 px lebih kiri daripada foto owner.
        wadahMenu.setBorder(BorderFactory.createEmptyBorder(Tema.skala(pemilik ? 15 : 18),
                Tema.skala(pemilik ? 20 : 18), 0, Tema.skala(13)));

        JLabel seksi = new JLabel(pemilik ? "MENU OWNER" : "MENU KASIR");
        seksi.setFont(Tema.hurufBerspasi(Font.BOLD, Tema.HURUF_SEKSI, 0.14f));
        seksi.setForeground(Tema.TEKS_REDUP);
        seksi.setBorder(BorderFactory.createEmptyBorder(0, Tema.skala(5), 0, 0));
        wadahMenu.add(seksi);
        wadahMenu.add(Box.createVerticalStrut(Tema.skala(6)));

        int tinggiItem = pemilik ? 42 : 36;
        int indentasi = 12;
        int jarakIkon = pemilik ? 5 : 6;
        int jarakAntarItem = pemilik ? 5 : 4;
        boolean pertama = true;
        for (String[] baris : menu) {
            ItemMenu item = new ItemMenu(baris[0], Ikon.valueOf(baris[1]), tinggiItem,
                    indentasi, jarakIkon);
            item.addActionListener(e -> pilih(baris[0], saatPilih));
            daftarMenu.put(baris[0], item);
            if (!pertama) {
                wadahMenu.add(Box.createVerticalStrut(Tema.skala(jarakAntarItem)));
            }
            wadahMenu.add(item);
            pertama = false;
        }
        wadahMenu.add(Box.createVerticalGlue());

        add(wadahMenu, BorderLayout.CENTER);
        add(new KartuPengguna(pengguna), BorderLayout.SOUTH);
        daftarMenu.get(menuAktif).setAktif(true);
    }

    private void pilih(String label, Consumer<String> saatPilih) {
        // Sengaja tidak berhenti saat label = menu aktif: sub-layar Master Data (Supplier/
        // Kategori) memakai sorotan induk yang sama, jadi klik ulang harus tetap berpindah.
        ItemMenu sebelumnya = daftarMenu.get(menuAktif);
        if (sebelumnya != null) {
            sebelumnya.setAktif(false);
        }
        menuAktif = label;
        ItemMenu baru = daftarMenu.get(label);
        if (baru != null) {
            baru.setAktif(true);
        }
        saatPilih.accept(label);
    }

    /** Tandai menu aktif tanpa memicu perpindahan layar (dipakai saat shell dibuka). */
    public void setMenuAktif(String label) {
        ItemMenu sebelumnya = daftarMenu.get(menuAktif);
        if (sebelumnya != null) {
            sebelumnya.setAktif(false);
        }
        menuAktif = label;
        ItemMenu baru = daftarMenu.get(label);
        if (baru != null) {
            baru.setAktif(true);
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setColor(Tema.GARIS_TERANG);
        g2.drawLine(getWidth() - 1, 0, getWidth() - 1, getHeight());
        g2.dispose();
    }

    /** Kartu pengguna di kaki sidebar dengan avatar inisial sesuai peran (foto acuan). */
    private static final class KartuPengguna extends JPanel {

        KartuPengguna(User pengguna) {
            setOpaque(false);
            setLayout(new BorderLayout());
            setBorder(BorderFactory.createEmptyBorder(Tema.skala(12), Tema.skala(22), Tema.skala(20), Tema.skala(14)));
            add(new Avatar(pengguna), BorderLayout.WEST);

            JPanel teks = new JPanel();
            teks.setOpaque(false);
            teks.setLayout(new BoxLayout(teks, BoxLayout.Y_AXIS));
            teks.setBorder(BorderFactory.createEmptyBorder(Tema.skala(3), Tema.skala(8), 0, 0));
            JLabel nama = new JLabel(pengguna.getNamaLengkap());
            nama.setFont(Tema.huruf(Font.BOLD, 10f));
            nama.setForeground(Tema.TEKS);
            JLabel peran = new JLabel("PEMILIK".equals(pengguna.getRole()) ? "Owner / Pemilik Toko" : "Kasir");
            peran.setFont(Tema.huruf(Font.PLAIN, 9f));
            peran.setForeground(Tema.TEKS_REDUP);
            teks.add(nama);
            teks.add(peran);
            add(teks, BorderLayout.CENTER);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(Tema.GARIS_TERANG);
            g2.drawLine(Tema.skala(14), 0, getWidth() - Tema.skala(14), 0);
            g2.dispose();
        }
    }

    private static final class Avatar extends JPanel {

        private final String inisial;
        private final boolean pemilik;
        private final int ukuran = Tema.skala(30);

        Avatar(User pengguna) {
            this.inisial = inisial(pengguna.getNamaLengkap());
            this.pemilik = "PEMILIK".equals(pengguna.getRole());
            setOpaque(false);
            setPreferredSize(new Dimension(ukuran, ukuran));
            setMinimumSize(new Dimension(ukuran, ukuran));
            setMaximumSize(new Dimension(ukuran, ukuran));
        }

        private static String inisial(String nama) {
            if (nama == null || nama.isBlank()) {
                return "?";
            }
            String[] bagian = nama.trim().split("\\s+");
            StringBuilder hasil = new StringBuilder();
            for (int i = 0; i < bagian.length && i < 2; i++) {
                hasil.append(Character.toUpperCase(bagian[i].charAt(0)));
            }
            return hasil.toString();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            double sisi = ukuran - 1.0;
            if (pemilik) {
                g2.setColor(Tema.AKSEN);
                g2.fill(new Ellipse2D.Double(0.5, 0.5, sisi, sisi));
            } else {
                g2.setColor(Tema.PERMUKAAN);
                g2.fill(new Ellipse2D.Double(0.5, 0.5, sisi, sisi));
                g2.setColor(new Color(0xE4E6EA));
                g2.draw(new Ellipse2D.Double(0.5, 0.5, sisi, sisi));
            }
            g2.setFont(Tema.huruf(Font.BOLD, 9f));
            g2.setColor(pemilik ? Color.WHITE : Tema.TEKS);
            java.awt.FontMetrics fm = g2.getFontMetrics();
            int x = (ukuran - fm.stringWidth(inisial)) / 2;
            int y = (ukuran - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(inisial, x, y);
            g2.dispose();
        }
    }
}
