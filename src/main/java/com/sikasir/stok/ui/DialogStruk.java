package com.sikasir.stok.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Window;
import java.util.concurrent.ExecutionException;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import com.sikasir.stok.KonteksAplikasi;
import com.sikasir.stok.model.User;
import com.sikasir.stok.service.PenjualanService;

/**
 * Dialog pratinjau struk (L11). Menampilkan kartu struk sesuai foto {@code Struk.png}
 * dan menyediakan cetak lewat printer sistem serta void khusus PEMILIK (L12).
 */
public class DialogStruk extends JDialog {

    private final KonteksAplikasi konteks;
    private final User pengguna;
    private final long penjualanId;
    private final Runnable setelahBerubah;

    private final PanelStruk struk = new PanelStruk(null);
    private final JLabel status = Ui.label(" ", false, 9f, Tema.BAHAYA);
    private final TombolBulat tombolVoid = new TombolBulat("Void Transaksi",
            Ikon.HAPUS.ikon(14, Tema.BAHAYA), Tema.MERAH_LEMBUT, Tema.BAHAYA,
            Tema.MERAH_GARIS, 8, 34, 10f, 0f);
    private final TombolBulat tombolCetak = new TombolBulat("Cetak",
            Ikon.PRINTER.ikon(14, Color.WHITE), Tema.AKSEN, Color.WHITE, null, 8, 34, 10f, 0f);
    private final TombolBulat tombolTutup = new TombolBulat("Tutup", null,
            Tema.PERMUKAAN, Tema.TEKS_LEMBUT, Tema.GARIS, 8, 34, 10f, 0f);

    private PenjualanService.StrukPenjualan data;

    public DialogStruk(Component induk, KonteksAplikasi konteks, User pengguna, long penjualanId,
                       Runnable setelahBerubah) {
        super(indukWindow(induk), "Pratinjau Struk " + Ui.nomorTrx(penjualanId),
                ModalityType.APPLICATION_MODAL);
        this.konteks = konteks;
        this.pengguna = pengguna;
        this.penjualanId = penjualanId;
        this.setelahBerubah = setelahBerubah;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        tombolVoid.addActionListener(e -> voidTransaksi());
        tombolCetak.addActionListener(e -> cetak());
        tombolTutup.addActionListener(e -> dispose());

        setContentPane(buatIsi());
        pack();
        setResizable(false);
        setLocationRelativeTo(induk);
        muatData();
    }

    private JPanel buatIsi() {
        JPanel akar = new LatarTitik(new BorderLayout());
        akar.setBorder(BorderFactory.createEmptyBorder(Tema.skala(18), Tema.skala(20),
                Tema.skala(16), Tema.skala(20)));

        JPanel tengah = Ui.transparan(null);
        tengah.setLayout(new BoxLayout(tengah, BoxLayout.X_AXIS));
        tengah.add(Box.createHorizontalGlue());
        tengah.add(struk);
        tengah.add(Box.createHorizontalGlue());
        akar.add(tengah, BorderLayout.CENTER);

        JPanel kaki = Ui.transparan(new BorderLayout());
        kaki.setBorder(BorderFactory.createEmptyBorder(Tema.skala(12), 0, 0, 0));
        JPanel kiri = Ui.transparan(null);
        kiri.setLayout(new BoxLayout(kiri, BoxLayout.X_AXIS));
        kiri.add(tombolVoid);
        kiri.add(Box.createHorizontalStrut(Tema.skala(10)));
        kiri.add(status);
        JPanel kanan = Ui.transparan(null);
        kanan.setLayout(new BoxLayout(kanan, BoxLayout.X_AXIS));
        kanan.add(tombolTutup);
        kanan.add(Box.createHorizontalStrut(Tema.skala(8)));
        kanan.add(tombolCetak);
        kaki.add(kiri, BorderLayout.WEST);
        kaki.add(kanan, BorderLayout.EAST);
        akar.add(kaki, BorderLayout.SOUTH);

        boolean pemilik = pengguna != null && "PEMILIK".equals(pengguna.getRole());
        tombolVoid.setVisible(pemilik);
        return akar;
    }

    private void muatData() {
        new SwingWorker<PenjualanService.StrukPenjualan, Void>() {
            @Override
            protected PenjualanService.StrukPenjualan doInBackground() {
                return konteks.penjualan().struk(penjualanId);
            }

            @Override
            protected void done() {
                try {
                    data = get();
                    struk.setData(data);
                    boolean lunas = "LUNAS".equals(data.penjualan().getStatus());
                    tombolVoid.setVisible(tombolVoid.isVisible() && lunas);
                    if (!lunas) {
                        status.setForeground(Tema.BAHAYA);
                        status.setText("VOID · stok sudah dikembalikan");
                    }
                    pack();
                    setLocationRelativeTo(getOwner());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    status.setForeground(Tema.BAHAYA);
                    status.setText(pesan(e.getCause()));
                }
            }
        }.execute();
    }

    private void cetak() {
        if (data == null) {
            return;
        }
        if (Cetak.cetak(this, struk, "Struk " + Ui.nomorTrx(penjualanId))) {
            Toast.sukses(this, "Struk " + Ui.nomorTrx(penjualanId) + " dikirim ke printer.");
        }
    }

    private void voidTransaksi() {
        if (data == null) {
            return;
        }
        new DialogVoidPIN(this, konteks, pengguna, data.penjualan()).setVisible(true);
        // Dialog void menutup diri saat berhasil; muat ulang status agar tombol Void hilang.
        muatData();
        if (setelahBerubah != null) {
            setelahBerubah.run();
        }
    }

    /** Kartu struk saja — dipakai harness tangkapan layar untuk pembanding foto L11. */
    PanelStruk komponenStruk() {
        return struk;
    }

    private static Window indukWindow(Component induk) {
        if (induk instanceof Window w) {
            return w;
        }
        return induk == null ? null : SwingUtilities.getWindowAncestor(induk);
    }

    private static String pesan(Throwable t) {
        return t == null || t.getMessage() == null ? "kesalahan tidak diketahui" : t.getMessage();
    }

    /** Latar abu-abu bertitik seperti kanvas foto Struk.png. */
    private static final class LatarTitik extends JPanel {

        LatarTitik(java.awt.LayoutManager layout) {
            super(layout);
            setOpaque(true);
            setBackground(new Color(0xEFF1F2));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(0xE2E6EA));
            int langkah = Math.max(4, Tema.skala(8));
            int titik = Math.max(1, Tema.skala(1));
            for (int y = 0; y < getHeight(); y += langkah) {
                for (int x = 0; x < getWidth(); x += langkah) {
                    g2.fillOval(x, y, titik, titik);
                }
            }
            g2.dispose();
        }
    }
}
