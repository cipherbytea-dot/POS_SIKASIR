package com.sikasir.stok.ui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

import com.sikasir.stok.model.Produk;

/** Kartu produk POS: kategori, stok, nama, harga per pcs; seluruh kartu dapat diklik. */
public class TileProdukButton extends JButton {

    private final JLabel labelKategori = Ui.label("", false, 9.25f, Tema.TEKS_LEMBUT);
    private final JPanel wadahChip = Ui.transparan(new BorderLayout());
    private final JLabel labelNama;
    private final JLabel labelHarga;
    private final JLabel labelSatuan = Ui.label("per pcs", false, 9f, Tema.TEKS_REDUP);
    private Produk produk;

    public TileProdukButton(Produk produk, Color warnaIkatan) {
        this.produk = produk;
        setLayout(new BorderLayout());
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(BorderFactory.createEmptyBorder(Tema.skala(12), Tema.skala(14), Tema.skala(11), Tema.skala(14)));

        labelKategori.setText("");
        labelKategori.setIcon(KartuKPI.titik(warnaIkatan, 7));
        labelKategori.setIconTextGap(Tema.skala(6));
        JPanel kiriAtas = Ui.transparan(null);
        kiriAtas.setLayout(new BoxLayout(kiriAtas, BoxLayout.X_AXIS));
        kiriAtas.add(labelKategori);
        JPanel atas = Ui.transparan(new BorderLayout());
        atas.add(kiriAtas, BorderLayout.WEST);
        atas.add(wadahChip, BorderLayout.EAST);

        labelNama = Ui.label(produk == null ? "" : produk.getNama(), true, 11.5f, Tema.TEKS);
        labelHarga = Ui.label(produk == null ? "" : Ui.rupiah(produk.getHargaJual()), true, 12.25f, Tema.TEKS);
        JPanel bawah = Ui.transparan(new BorderLayout());
        bawah.add(labelSatuan, BorderLayout.WEST);
        bawah.add(labelHarga, BorderLayout.EAST);

        add(atas, BorderLayout.NORTH);
        add(labelNama, BorderLayout.CENTER);
        add(bawah, BorderLayout.SOUTH);
        perbaruiChipStok();
        setToolTipText(produk == null ? "" : produk.getNama() + " · stok " + produk.getStokPcs() + " pcs");
    }

    /** Tetapkan label kategori (nama &amp; warna sudah di-resolve layar dari MasterService). */
    public void setKategori(String nama, Color warna) {
        labelKategori.setText(nama);
        labelKategori.setIcon(KartuKPI.titik(warna, 7));
        labelKategori.setIconTextGap(Tema.skala(6));
    }

    public Produk getProduk() {
        return produk;
    }

    public void setProduk(Produk produkBaru) {
        this.produk = produkBaru;
        if (produkBaru != null) {
            labelNama.setText(produkBaru.getNama());
            labelHarga.setText(Ui.rupiah(produkBaru.getHargaJual()));
            setToolTipText(produkBaru.getNama() + " · stok " + produkBaru.getStokPcs() + " pcs");
        }
        perbaruiChipStok();
    }

    private void perbaruiChipStok() {
        wadahChip.removeAll();
        if (produk == null) {
            return;
        }
        int stok = produk.getStokPcs();
        Chip chip;
        if (stok <= 0) {
            chip = new Chip("Habis", Ikon.SERU, Tema.MERAH_LEMBUT, Tema.BAHAYA, Tema.MERAH_GARIS,
                    Tema.BAHAYA, 19, 8.25f, 7, 3);
        } else if (stok <= produk.getStokMinimum()) {
            chip = new Chip("Sisa " + stok, Ikon.PERINGATAN, Tema.KUNING_LEMBUT, Tema.KUNING,
                    Tema.KUNING_GARIS, Tema.KUNING, 19, 8.25f, 7, 3);
        } else {
            chip = new Chip("Stok " + stok, Ikon.KOTAK, Tema.PERMUKAAN, Tema.TEKS_LEMBUT, Tema.GARIS,
                    Tema.TEKS_LEMBUT, 19, 8.25f, 7, 3);
        }
        wadahChip.add(chip, BorderLayout.EAST);
        wadahChip.revalidate();
        wadahChip.repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        double w = getWidth() - 1.0;
        double h = getHeight() - 1.0;
        boolean hidup = produk != null && produk.getStokPcs() > 0;
        g2.setColor(hidup ? Tema.PERMUKAAN : new Color(0xFAFBFC));
        g2.fill(new RoundRectangle2D.Double(0.5, 0.5, w, h, Tema.skala(12), Tema.skala(12)));
        g2.setColor(getModel().isRollover() && hidup ? Tema.AKSEN : Tema.GARIS_KARTU);
        g2.setStroke(new BasicStroke(getModel().isRollover() && hidup ? 1.6f : 1f));
        g2.draw(new RoundRectangle2D.Double(0.5, 0.5, w, h, Tema.skala(12), Tema.skala(12)));
        g2.dispose();
        super.paintComponent(g);
    }
}
