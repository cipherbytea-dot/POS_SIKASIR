package com.sikasir.stok.ui;

import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.print.PageFormat;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;

import javax.swing.JOptionPane;

/**
 * Cetak komponen Swing lewat dialog sistem ({@code PrinterJob}), tanpa library PDF tambahan.
 *
 * <p>Isi dirender ke gambar terlebih dahulu agar hasil cetak identik dengan tampilan layar.
 * Bila pengguna memilih "Print to File" pada dialog sistem, hasilnya menjadi berkas PDF/PS.
 */
public final class Cetak {

    private Cetak() {
        // kelas utilitas
    }

    /** Tampilkan dialog cetak; mengembalikan true bila pengguna menekan Cetak. */
    public static boolean cetak(Component induk, Component isi, String judul) {
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName(judul);
        job.setPrintable((grafik, format, indeks) -> {
            if (indeks > 0) {
                return java.awt.print.Printable.NO_SUCH_PAGE;
            }
            BufferedImage gambar = new BufferedImage(Math.max(1, isi.getWidth()),
                    Math.max(1, isi.getHeight()), BufferedImage.TYPE_INT_RGB);
            Graphics2D g2 = gambar.createGraphics();
            isi.printAll(g2);
            g2.dispose();
            return gambarPadaHalaman(grafik, gambar, format);
        });
        if (!job.printDialog()) {
            return false;
        }
        try {
            job.print();
            return true;
        } catch (PrinterException e) {
            JOptionPane.showMessageDialog(induk, "Gagal mencetak: " + e.getMessage(),
                    "Cetak", JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }

    private static int gambarPadaHalaman(Graphics grafik, BufferedImage gambar, PageFormat format) {
        Graphics2D g2 = (Graphics2D) grafik.create();
        double skala = Math.min(format.getImageableWidth() / gambar.getWidth(),
                format.getImageableHeight() / gambar.getHeight());
        skala = Math.min(1.0, skala);
        g2.translate(format.getImageableX(), format.getImageableY());
        g2.scale(skala, skala);
        g2.drawImage(gambar, 0, 0, null);
        g2.dispose();
        return java.awt.print.Printable.PAGE_EXISTS;
    }
}
