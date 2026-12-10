package com.sikasir.stok.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

import javax.swing.Icon;

/**
 * Ikon outline satu keluarga (gaya garis 24 px) yang digambar sendiri dengan Graphics2D.
 *
 * <p>Dibuat manual agar tidak menambah dependency ikon apa pun (AGENTS §1.2) dan warnanya
 * selalu mengikuti tema; bentuknya mengikuti ikon pada foto acuan {@code ui-referensi/}.
 */
public enum Ikon {

    LOGO, MATA, MATA_TUTUP, PENGGUNA, PERISAI_CENTANG, JAM, PRINTER, MASUK, KELUAR,
    DASBOR, KASIR, KOTAK, TRUK, PAPAN_CENTANG, BRANKAS, GRAFIK, GEAR,
    CARI, TAMBAH, PENSIL, PANAH_KIRI, PANAH_KANAN, PANAH_BAWAH, KALENDER, PERINGATAN,
    INFO, CENTANG, SILANG, CENTANG_LINGKAR, SILANG_LINGKAR, STRUK, UANG, HAPUS, SERU, PERSEN,
    TREN_NAIK, AWAN_NAIK;

    /**
     * Satu piksel pada ukuran ikon menu (17 px) expressed dalam satuan kanvas 24.
     * Dipakai untuk menggeser gambar ikon agar posisinya sama dengan foto acuan.
     */
    private static final double SATUAN = 24.0 / 17.0;

    /** Ikon berukuran {@code ukuran} piksel (satuan kanvas foto) — otomatis diskalakan. */
    public Icon ikon(int ukuran, Color warna) {
        return new Gambar(this, Tema.skala(ukuran), warna, 2.2f * (float) Tema.SKALA);
    }

    /** Ikon dengan ketebalan garis khusus (dipakai logo agar lebih tegas) — otomatis diskalakan. */
    public Icon ikon(int ukuran, Color warna, float tebal) {
        return new Gambar(this, Tema.skala(ukuran), warna, tebal * (float) Tema.SKALA);
    }

    private static final class Gambar implements Icon {

        private final Ikon jenis;
        private final int ukuran;
        private final Color warna;
        private final float tebal;

        Gambar(Ikon jenis, int ukuran, Color warna, float tebal) {
            this.jenis = jenis;
            this.ukuran = ukuran;
            this.warna = warna;
            this.tebal = tebal;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g2.translate(x, y);
            g2.scale(ukuran / 24.0, ukuran / 24.0);
            g2.setColor(warna);
            g2.setStroke(new BasicStroke(tebal, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            lukis(jenis, g2);
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return ukuran;
        }

        @Override
        public int getIconHeight() {
            return ukuran;
        }
    }

    private static void lukis(Ikon jenis, Graphics2D g) {
        switch (jenis) {
            case LOGO -> lukisLogo(g);
            case MATA -> lukisMata(g, false);
            case MATA_TUTUP -> lukisMata(g, true);
            case PENGGUNA -> lukisPengguna(g);
            case PERISAI_CENTANG -> lukisPerisai(g);
            case JAM -> lukisJam(g);
            case PRINTER -> lukisPrinter(g);
            case MASUK -> lukisMasuk(g);
            case KELUAR -> lukisKeluar(g);
            case DASBOR -> lukisDasbor(g);
            case KASIR -> lukisKasir(g);
            case KOTAK -> lukisKotak(g);
            case TRUK -> lukisTruk(g);
            case PAPAN_CENTANG -> lukisPapanCentang(g);
            case BRANKAS -> lukisBrankas(g);
            case GRAFIK -> lukisGrafik(g);
            case GEAR -> lukisGear(g);
            case CARI -> lukisCari(g);
            case TAMBAH -> lukisTambah(g);
            case PENSIL -> lukisPensil(g);
            case PANAH_KIRI -> lukisPanah(g, true);
            case PANAH_KANAN -> lukisPanah(g, false);
            case PANAH_BAWAH -> lukisPanahBawah(g);
            case KALENDER -> lukisKalender(g);
            case PERINGATAN -> lukisPeringatan(g);
            case INFO -> lukisInfo(g);
            case CENTANG -> lukisCentang(g);
            case SILANG -> lukisSilang(g);
            case CENTANG_LINGKAR -> lukisCentangLingkar(g);
            case SILANG_LINGKAR -> lukisSilangLingkar(g);
            case STRUK -> lukisStruk(g);
            case UANG -> lukisUang(g);
            case HAPUS -> lukisHapus(g);
            case SERU -> lukisSeru(g);
            case PERSEN -> lukisPersen(g);
            case TREN_NAIK -> lukisTrenNaik(g);
            case AWAN_NAIK -> lukisAwanNaik(g);
            default -> throw new IllegalStateException("Ikon tidak dikenal: " + jenis);
        }
    }

    /** Toko/kios dengan kanopi bergelombang dan badan toko — lambang aplikasi pada foto acuan. */
    private static void lukisLogo(Graphics2D g) {
        // Kanopi: garis atas, sisi pendek, lalu tiga gelombang ke bawah seperti tenda toko.
        Path2D kanopi = new Path2D.Double();
        kanopi.moveTo(2.8, 3.2);
        kanopi.lineTo(21.2, 3.2);
        kanopi.lineTo(21.2, 9.6);
        kanopi.curveTo(19.5, 10.9, 17.6, 10.9, 15.9, 9.6);
        kanopi.curveTo(14.2, 10.9, 12.3, 10.9, 10.6, 9.6);
        kanopi.curveTo(8.9, 10.9, 7.0, 10.9, 5.3, 9.6);
        kanopi.curveTo(4.5, 10.2, 3.6, 10.3, 2.8, 9.6);
        kanopi.closePath();
        g.draw(kanopi);
        // Tiga garis gantung di dalam kanopi (foto acuan: lima garis vertikal termasuk tepi).
        for (double x : new double[] {7.6, 12.0, 16.4}) {
            Path2D garis = new Path2D.Double();
            garis.moveTo(x, 4.6);
            garis.lineTo(x, 8.6);
            g.draw(garis);
        }

        // Badan toko: dua sisi + alas, terbuka di bawah kanopi seperti foto acuan.
        Path2D badan = new Path2D.Double();
        badan.moveTo(3.6, 9.6);
        badan.lineTo(3.6, 19.2);
        badan.lineTo(20.4, 19.2);
        badan.lineTo(20.4, 9.6);
        g.draw(badan);
    }

    private static void lukisMata(Graphics2D g, boolean tutup) {
        Path2D kelopak = new Path2D.Double();
        kelopak.moveTo(2.8, 12);
        kelopak.curveTo(5.2, 8.3, 8.4, 6.5, 12, 6.5);
        kelopak.curveTo(15.6, 6.5, 18.8, 8.3, 21.2, 12);
        kelopak.curveTo(18.8, 15.7, 15.6, 17.5, 12, 17.5);
        kelopak.curveTo(8.4, 17.5, 5.2, 15.7, 2.8, 12);
        kelopak.closePath();
        g.draw(kelopak);
        g.draw(new Ellipse2D.Double(9.6, 9.6, 4.8, 4.8));
        if (tutup) {
            Path2D garis = new Path2D.Double();
            garis.moveTo(4.2, 4.2);
            garis.lineTo(19.8, 19.8);
            g.draw(garis);
        }
    }

    private static void lukisPengguna(Graphics2D g) {
        g.draw(new Ellipse2D.Double(9.2, 5.6, 5.6, 5.6));
        Path2D badan = new Path2D.Double();
        badan.moveTo(6.2, 19.8);
        badan.curveTo(6.4, 16.2, 8.9, 14.3, 12, 14.3);
        badan.curveTo(15.1, 14.3, 17.6, 16.2, 17.8, 19.8);
        g.draw(badan);
    }

    private static void lukisPerisai(Graphics2D g) {
        Path2D perisai = new Path2D.Double();
        perisai.moveTo(12, 3.2);
        perisai.lineTo(19, 5.8);
        perisai.lineTo(19, 10.8);
        perisai.curveTo(19, 15, 16.2, 18.2, 12, 19.8);
        perisai.curveTo(7.8, 18.2, 5, 15, 5, 10.8);
        perisai.lineTo(5, 5.8);
        perisai.closePath();
        g.draw(perisai);
        Path2D centang = new Path2D.Double();
        centang.moveTo(9.1, 11.6);
        centang.lineTo(11.2, 13.7);
        centang.lineTo(15, 9.8);
        g.draw(centang);
    }

    private static void lukisJam(Graphics2D g) {
        g.draw(new Ellipse2D.Double(4.2, 4.2, 15.6, 15.6));
        Path2D jarum = new Path2D.Double();
        jarum.moveTo(12, 8);
        jarum.lineTo(12, 12.3);
        jarum.lineTo(14.9, 14.2);
        g.draw(jarum);
    }

    private static void lukisPrinter(Graphics2D g) {
        Path2D kertas = new Path2D.Double();
        kertas.moveTo(7.2, 8);
        kertas.lineTo(7.2, 3.8);
        kertas.lineTo(16.8, 3.8);
        kertas.lineTo(16.8, 8);
        g.draw(kertas);
        g.draw(new RoundRectangle2D.Double(3.6, 8, 16.8, 8, 3, 3));
        g.draw(new RoundRectangle2D.Double(7, 13, 10, 7.2, 2, 2));
        g.fill(new Ellipse2D.Double(16.6, 10.4, 1.5, 1.5));
    }

    private static void lukisMasuk(Graphics2D g) {
        Path2D kurung = new Path2D.Double();
        kurung.moveTo(14.4, 3.8);
        kurung.lineTo(19, 3.8);
        kurung.lineTo(19, 20.2);
        kurung.lineTo(14.4, 20.2);
        g.draw(kurung);
        Path2D panah = new Path2D.Double();
        panah.moveTo(3.6, 12);
        panah.lineTo(14.4, 12);
        panah.moveTo(10.2, 7.8);
        panah.lineTo(14.4, 12);
        panah.lineTo(10.2, 16.2);
        g.draw(panah);
    }

    private static void lukisKeluar(Graphics2D g) {
        Path2D kurung = new Path2D.Double();
        kurung.moveTo(9.6, 3.8);
        kurung.lineTo(5, 3.8);
        kurung.lineTo(5, 20.2);
        kurung.lineTo(9.6, 20.2);
        g.draw(kurung);
        Path2D panah = new Path2D.Double();
        panah.moveTo(9.6, 12);
        panah.lineTo(17.2, 12);
        panah.moveTo(13.6, 8.4);
        panah.lineTo(17.2, 12);
        panah.lineTo(13.6, 15.6);
        g.draw(panah);
    }

    /** Empat kotak ukuran berselang-seling seperti ikon Dashboard pada foto. */
    private static void lukisDasbor(Graphics2D g) {
        g.draw(new RoundRectangle2D.Double(3.8, 3.8, 6.4, 6.4, 2, 2));
        g.draw(new RoundRectangle2D.Double(13.4, 3.8, 6.8, 5.4, 2, 2));
        g.draw(new RoundRectangle2D.Double(3.8, 13.4, 5.4, 6.8, 2, 2));
        g.draw(new RoundRectangle2D.Double(12.6, 12.6, 7.6, 7.6, 2, 2));
    }

    /** Mesin kasir: layar atas, badan berbentuk timbunan, deretan tombol, dan alas lebar. */
    private static void lukisKasir(Graphics2D g) {
        g.draw(new RoundRectangle2D.Double(7, 0, 10, 3.4, 1.4, 1.4));
        Path2D badan = new Path2D.Double();
        badan.moveTo(6.6, 5.2);
        badan.lineTo(17.4, 5.2);
        badan.lineTo(19.6, 14.2);
        badan.lineTo(4.4, 14.2);
        badan.closePath();
        g.draw(badan);
        for (double y : new double[] {8.0, 10.4}) {
            for (double x : new double[] {8.4, 12.0, 15.6}) {
                g.fill(new Ellipse2D.Double(x - 0.7, y - 0.7, 1.4, 1.4));
            }
        }
        Path2D alas = new Path2D.Double();
        alas.moveTo(3, 17.2);
        alas.lineTo(21, 17.2);
        g.draw(alas);
    }

    /** Kotak arsip: tutup lebar + badan dengan celah label. */
    private static void lukisKotak(Graphics2D g) {
        g.translate(0, -2 * SATUAN);
        g.draw(new RoundRectangle2D.Double(4, 4.4, 16, 4, 1.4, 1.4));
        g.draw(new RoundRectangle2D.Double(4.6, 8.4, 14.8, 11.2, 1.8, 1.8));
        Path2D celah = new Path2D.Double();
        celah.moveTo(9, 12.6);
        celah.lineTo(15, 12.6);
        g.draw(celah);
    }

    /** Truk pengiriman: bak kotak, kabin kanan, dua roda. */
    private static void lukisTruk(Graphics2D g) {
        g.translate(0, -3 * SATUAN);
        g.draw(new RoundRectangle2D.Double(2.8, 7, 10.7, 9.2, 2, 2));
        Path2D kabin = new Path2D.Double();
        kabin.moveTo(13.5, 10.4);
        kabin.lineTo(17.1, 10.4);
        kabin.lineTo(20.2, 13.4);
        kabin.lineTo(20.2, 16.2);
        kabin.lineTo(13.5, 16.2);
        kabin.closePath();
        g.draw(kabin);
        g.draw(new Ellipse2D.Double(4.9, 16.4, 3.8, 3.8));
        g.draw(new Ellipse2D.Double(15.2, 16.4, 3.8, 3.8));
    }

    /** Papan jalan (clipboard) dengan daftar + centang — ikon Stock Opname. */
    private static void lukisPapanCentang(Graphics2D g) {
        g.translate(0, -1 * SATUAN);
        g.draw(new RoundRectangle2D.Double(5, 4.4, 14, 15.8, 2, 2));
        g.draw(new RoundRectangle2D.Double(8.8, 2.8, 6.4, 3.4, 1.4, 1.4));
        Path2D daftar = new Path2D.Double();
        daftar.moveTo(8.3, 10);
        daftar.lineTo(15.7, 10);
        daftar.moveTo(8.3, 12.8);
        daftar.lineTo(15.7, 12.8);
        daftar.moveTo(8.3, 15.6);
        daftar.lineTo(11.6, 15.6);
        g.draw(daftar);
        Path2D centang = new Path2D.Double();
        centang.moveTo(13.2, 16);
        centang.lineTo(14.6, 17.4);
        centang.lineTo(16.9, 14.8);
        g.draw(centang);
    }

    /** Brankas/registrasi kas: tombol tambah-kurang di atas, garis bawah. */
    private static void lukisBrankas(Graphics2D g) {
        g.translate(0, -1 * SATUAN);
        g.draw(new RoundRectangle2D.Double(4, 4.4, 16, 15.6, 2.4, 2.4));
        Path2D tambah = new Path2D.Double();
        tambah.moveTo(6.9, 9.2);
        tambah.lineTo(9.9, 9.2);
        tambah.moveTo(8.4, 7.7);
        tambah.lineTo(8.4, 10.7);
        g.draw(tambah);
        Path2D kurang = new Path2D.Double();
        kurang.moveTo(13.9, 9.2);
        kurang.lineTo(16.9, 9.2);
        g.draw(kurang);
        Path2D garis = new Path2D.Double();
        garis.moveTo(7.2, 14.6);
        garis.lineTo(16.8, 14.6);
        g.draw(garis);
    }

    private static void lukisGrafik(Graphics2D g) {
        g.translate(0, -3 * SATUAN);
        g.draw(new RoundRectangle2D.Double(4.4, 12.4, 3.8, 7.4, 1.4, 1.4));
        g.draw(new RoundRectangle2D.Double(10.1, 7.6, 3.8, 12.2, 1.4, 1.4));
        g.draw(new RoundRectangle2D.Double(15.8, 10.2, 3.8, 9.6, 1.4, 1.4));
    }

    private static void lukisGear(Graphics2D g) {
        java.awt.Stroke asli = g.getStroke();
        g.translate(0, -1 * SATUAN);
        g.setStroke(new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Ellipse2D.Double(6.4, 6.4, 11.2, 11.2));
        for (int i = 0; i < 8; i++) {
            double sudut = Math.toRadians(i * 45);
            double x1 = 12 + Math.cos(sudut) * 7.0;
            double y1 = 12 + Math.sin(sudut) * 7.0;
            double x2 = 12 + Math.cos(sudut) * 9.4;
            double y2 = 12 + Math.sin(sudut) * 9.4;
            Path2D gigi = new Path2D.Double();
            gigi.moveTo(x1, y1);
            gigi.lineTo(x2, y2);
            g.draw(gigi);
        }
        g.fill(new Ellipse2D.Double(9.6, 9.6, 4.8, 4.8));
        g.setStroke(asli);
    }

    private static void lukisCari(Graphics2D g) {
        g.draw(new Ellipse2D.Double(4.2, 4.2, 10.2, 10.2));
        Path2D gagang = new Path2D.Double();
        gagang.moveTo(13.1, 13.1);
        gagang.lineTo(20.2, 20.2);
        g.draw(gagang);
    }

    private static void lukisTambah(Graphics2D g) {
        Path2D plus = new Path2D.Double();
        plus.moveTo(12, 4.6);
        plus.lineTo(12, 19.4);
        plus.moveTo(4.6, 12);
        plus.lineTo(19.4, 12);
        g.draw(plus);
    }

    private static void lukisPensil(Graphics2D g) {
        Path2D badan = new Path2D.Double();
        badan.moveTo(15.6, 4.6);
        badan.lineTo(19.4, 8.4);
        badan.lineTo(8.4, 19.4);
        badan.lineTo(3.8, 20.2);
        badan.lineTo(4.6, 15.6);
        badan.closePath();
        g.draw(badan);
        Path2D garis = new Path2D.Double();
        garis.moveTo(13.4, 6.8);
        garis.lineTo(17.2, 10.6);
        g.draw(garis);
    }

    private static void lukisPanah(Graphics2D g, boolean kiri) {
        Path2D panah = new Path2D.Double();
        if (kiri) {
            panah.moveTo(19, 12);
            panah.lineTo(5, 12);
            panah.moveTo(11, 6);
            panah.lineTo(5, 12);
            panah.lineTo(11, 18);
        } else {
            panah.moveTo(5, 12);
            panah.lineTo(19, 12);
            panah.moveTo(13, 6);
            panah.lineTo(19, 12);
            panah.lineTo(13, 18);
        }
        g.draw(panah);
    }

    private static void lukisPanahBawah(Graphics2D g) {
        Path2D panah = new Path2D.Double();
        panah.moveTo(6.5, 9.5);
        panah.lineTo(12, 15);
        panah.lineTo(17.5, 9.5);
        g.draw(panah);
    }

    private static void lukisKalender(Graphics2D g) {
        g.draw(new RoundRectangle2D.Double(4, 5.6, 16, 14.4, 2.4, 2.4));
        Path2D garis = new Path2D.Double();
        garis.moveTo(4, 10);
        garis.lineTo(20, 10);
        garis.moveTo(8.4, 3.6);
        garis.lineTo(8.4, 7);
        garis.moveTo(15.6, 3.6);
        garis.lineTo(15.6, 7);
        g.draw(garis);
    }

    private static void lukisPeringatan(Graphics2D g) {
        Path2D segitiga = new Path2D.Double();
        segitiga.moveTo(12, 3.8);
        segitiga.lineTo(21, 19.4);
        segitiga.lineTo(3, 19.4);
        segitiga.closePath();
        g.draw(segitiga);
        Path2D seru = new Path2D.Double();
        seru.moveTo(12, 9.2);
        seru.lineTo(12, 13.8);
        g.draw(seru);
        g.fill(new Ellipse2D.Double(11.3, 16.1, 1.4, 1.4));
    }

    private static void lukisInfo(Graphics2D g) {
        g.draw(new Ellipse2D.Double(3.6, 3.6, 16.8, 16.8));
        Path2D i = new Path2D.Double();
        i.moveTo(12, 10.6);
        i.lineTo(12, 16.4);
        g.draw(i);
        g.fill(new Ellipse2D.Double(11.3, 7.2, 1.4, 1.4));
    }

    private static void lukisCentang(Graphics2D g) {
        Path2D centang = new Path2D.Double();
        centang.moveTo(4.8, 12.6);
        centang.lineTo(9.8, 17.4);
        centang.lineTo(19.2, 7.2);
        g.draw(centang);
    }

    private static void lukisSilang(Graphics2D g) {
        Path2D silang = new Path2D.Double();
        silang.moveTo(6, 6);
        silang.lineTo(18, 18);
        silang.moveTo(18, 6);
        silang.lineTo(6, 18);
        g.draw(silang);
    }

    /** Centang di dalam lingkaran — badge status transaksi "Selesai" pada foto Dashboard. */
    private static void lukisCentangLingkar(Graphics2D g) {
        g.draw(new Ellipse2D.Double(3.6, 3.6, 16.8, 16.8));
        Path2D centang = new Path2D.Double();
        centang.moveTo(8.2, 12.2);
        centang.lineTo(10.8, 14.9);
        centang.lineTo(16, 9.2);
        g.draw(centang);
    }

    /** Lingkaran bergaris miring — badge status transaksi "Void" pada foto Dashboard. */
    private static void lukisSilangLingkar(Graphics2D g) {
        g.draw(new Ellipse2D.Double(3.6, 3.6, 16.8, 16.8));
        Path2D miring = new Path2D.Double();
        miring.moveTo(8, 8);
        miring.lineTo(16, 16);
        g.draw(miring);
    }

    private static void lukisStruk(Graphics2D g) {
        Path2D kertas = new Path2D.Double();
        kertas.moveTo(5.6, 3.6);
        kertas.lineTo(18.4, 3.6);
        kertas.lineTo(18.4, 20.4);
        kertas.lineTo(16, 18.8);
        kertas.lineTo(13.6, 20.4);
        kertas.lineTo(12, 18.8);
        kertas.lineTo(10.4, 20.4);
        kertas.lineTo(8, 18.8);
        kertas.lineTo(5.6, 20.4);
        kertas.closePath();
        g.draw(kertas);
        Path2D isi = new Path2D.Double();
        isi.moveTo(8.2, 8);
        isi.lineTo(15.8, 8);
        isi.moveTo(8.2, 11.4);
        isi.lineTo(15.8, 11.4);
        isi.moveTo(8.2, 14.8);
        isi.lineTo(13.4, 14.8);
        g.draw(isi);
    }

    /** Uang kertas: persegi panjang dengan lingkaran nominal di tengah (foto kembalian). */
    private static void lukisUang(Graphics2D g) {
        g.draw(new RoundRectangle2D.Double(2.6, 6, 18.8, 12, 2, 2));
        g.draw(new Ellipse2D.Double(9, 9.4, 6, 5.2));
    }

    private static void lukisHapus(Graphics2D g) {
        g.draw(new RoundRectangle2D.Double(6.4, 7.4, 11.2, 12.6, 1.8, 1.8));
        Path2D tutup = new Path2D.Double();
        tutup.moveTo(4.6, 6.4);
        tutup.lineTo(19.4, 6.4);
        tutup.moveTo(9.4, 3.8);
        tutup.lineTo(14.6, 3.8);
        tutup.moveTo(9.8, 10.4);
        tutup.lineTo(9.8, 17);
        tutup.moveTo(14.2, 10.4);
        tutup.lineTo(14.2, 17);
        g.draw(tutup);
    }

    private static void lukisSeru(Graphics2D g) {
        g.draw(new Ellipse2D.Double(3.6, 3.6, 16.8, 16.8));
        Path2D seru = new Path2D.Double();
        seru.moveTo(12, 7);
        seru.lineTo(12, 13.4);
        g.draw(seru);
        g.fill(new Ellipse2D.Double(11.3, 16.2, 1.4, 1.4));
    }

    /** Tanda persen: dua bulatan kecil dan garis diagonal (KPI Margin Kotor). */
    private static void lukisPersen(Graphics2D g) {
        g.translate(0, -1 * SATUAN);
        g.draw(new Ellipse2D.Double(5.2, 5.2, 4.8, 4.8));
        g.draw(new Ellipse2D.Double(14, 14, 4.8, 4.8));
        Path2D garis = new Path2D.Double();
        garis.moveTo(18, 5.6);
        garis.lineTo(6, 18.4);
        g.draw(garis);
    }

    /** Panah tren naik untuk keterangan KPI Omzet (foto L08). */
    private static void lukisTrenNaik(Graphics2D g) {
        g.translate(0, 1.4 * SATUAN);
        Path2D garis = new Path2D.Double();
        garis.moveTo(3.6, 16.2);
        garis.lineTo(8.6, 11.2);
        garis.lineTo(12.4, 14.4);
        garis.lineTo(19.6, 7.2);
        g.draw(garis);
        Path2D panah = new Path2D.Double();
        panah.moveTo(14.6, 7.2);
        panah.lineTo(19.6, 7.2);
        panah.lineTo(19.6, 12.2);
        g.draw(panah);
    }

    /** Awan dengan panah naik untuk kartu Backup (foto L10). */
    private static void lukisAwanNaik(Graphics2D g) {
        Path2D awan = new Path2D.Double();
        awan.moveTo(6.2, 18);
        awan.curveTo(3, 18, 2.4, 14, 5.4, 12.8);
        awan.curveTo(5.2, 8, 11.6, 6.4, 14.6, 10.2);
        awan.curveTo(19.4, 8.8, 22.2, 14.6, 18.4, 18);
        awan.closePath();
        g.draw(awan);
        Path2D panah = new Path2D.Double();
        panah.moveTo(12, 16.2);
        panah.lineTo(12, 10.8);
        g.draw(panah);
        Path2D ujung = new Path2D.Double();
        ujung.moveTo(9.4, 13.2);
        ujung.lineTo(12, 10.6);
        ujung.lineTo(14.6, 13.2);
        g.draw(ujung);
    }
}
