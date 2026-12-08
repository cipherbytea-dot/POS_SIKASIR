package com.sikasir.stok.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ExecutionException;
import java.util.logging.Logger;

import javax.print.PrintService;
import javax.print.PrintServiceLookup;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingWorker;
import javax.swing.Timer;

import com.sikasir.stok.model.SesiKasir;
import com.sikasir.stok.model.User;
import com.sikasir.stok.util.TanggalWaktu;

/**
 * Bar atas aplikasi: lambang, merek, chip peran; jam nyata, chip sesi AKTIF, dan tombol Keluar.
 *
 * <p>Layar POS memakai susunan foto tersendiri: sesi AKTIF tampil di kiri bersama subjudul
 * "Terminal Kasir Utama", sedangkan di kanan tampil status printer hasil deteksi nyata.
 */
public class BarAtas extends JPanel {

    private static final Logger LOG = Logger.getLogger(BarAtas.class.getName());
    private static final DateTimeFormatter FORMAT_JAM = DateTimeFormatter.ofPattern("HH:mm");

    private final User pengguna;
    private final SesiKasir sesi;
    private final Runnable aksiKeluar;
    private final JLabel labelJam = new JLabel();
    private final JPanel kiri = new JPanel(new BorderLayout());
    private final JPanel kanan = new JPanel(new BorderLayout());
    private final Timer pewaktu;

    private Chip chipPrinter;
    private String statusPrinter;
    private boolean modePos;

    public BarAtas(User pengguna, SesiKasir sesi, Runnable aksiKeluar) {
        this.pengguna = pengguna;
        this.sesi = sesi;
        this.aksiKeluar = aksiKeluar;
        setOpaque(false);
        setLayout(new BorderLayout());
        setPreferredSize(new java.awt.Dimension(0, Tema.skala(56)));

        kiri.setOpaque(false);
        kanan.setOpaque(false);
        labelJam.setFont(Tema.huruf(Font.PLAIN, 10f));
        labelJam.setForeground(Tema.TEKS_LEMBUT);
        labelJam.setText(TanggalWaktu.waktuSekarang().format(FORMAT_JAM));

        add(kiri, BorderLayout.WEST);
        add(kanan, BorderLayout.EAST);
        bangunUlang();

        // Jam pada foto adalah waktu nyata, bukan angka statis.
        pewaktu = new Timer(1000, e -> labelJam.setText(TanggalWaktu.waktuSekarang().format(FORMAT_JAM)));
        pewaktu.start();
    }

    /**
     * Susunan bar mengikuti foto layar POS: sesi di kiri, status printer di kanan.
     * Dipanggil setiap navigasi oleh {@link PanelShell}.
     */
    public void setModePos(boolean pos) {
        if (modePos == pos) {
            return;
        }
        modePos = pos;
        bangunUlang();
    }

    private void bangunUlang() {
        kiri.removeAll();
        kiri.add(buatKiri(), BorderLayout.WEST);
        kanan.removeAll();
        kanan.add(buatKanan(), BorderLayout.EAST);
        kiri.revalidate();
        kanan.revalidate();
        revalidate();
        repaint();
    }

    /** Hentikan pewaktu saat pengguna keluar agar tidak ada timer berjalan di latar. */
    public void hentikan() {
        pewaktu.stop();
    }

    private JPanel buatKiri() {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.X_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(Tema.skala(8), Tema.skala(23), 0, 0));

        PanelBulat lambang = new PanelBulat(9, Tema.AKSEN, null);
        lambang.setLayout(new BorderLayout());
        lambang.setPreferredSize(new java.awt.Dimension(Tema.skala(29), Tema.skala(29)));
        lambang.setMinimumSize(new java.awt.Dimension(Tema.skala(29), Tema.skala(29)));
        lambang.setMaximumSize(new java.awt.Dimension(Tema.skala(29), Tema.skala(29)));
        JLabel isiLambang = new JLabel(Ikon.LOGO.ikon(16, Color.WHITE, 1.9f));
        isiLambang.setHorizontalAlignment(JLabel.CENTER);
        lambang.add(isiLambang, BorderLayout.CENTER);
        lambang.setAlignmentY(CENTER_ALIGNMENT);

        JLabel merek = new JLabel("SIKASIR-STOK");
        merek.setFont(Tema.huruf(Font.BOLD, Tema.HURUF_MEREK));
        merek.setForeground(Tema.TEKS);

        boolean pemilik = "PEMILIK".equals(pengguna.getRole());
        // Foto: chip peran owner biru lembut tanpa garis; chip kasir latar hampir putih dengan garis tipis.
        Chip peran = pemilik
                ? new Chip("Owner (Pemilik)", Ikon.PERISAI_CENTANG,
                        Tema.AKSEN_LEMBUT, Tema.AKSEN, null, Tema.AKSEN, 19, 9f, 7, 3)
                : new Chip("Kasir", Ikon.PENGGUNA,
                        Tema.PERMUKAAN_LEMBUT, Tema.TEKS, Tema.GARIS_KARTU, Tema.AKSEN, 19, 9f, 7, 3);

        panel.add(lambang);
        panel.add(Box.createHorizontalStrut(Tema.skala(6)));

        if (modePos) {
            JPanel blokMerek = new JPanel();
            blokMerek.setOpaque(false);
            blokMerek.setLayout(new BoxLayout(blokMerek, BoxLayout.Y_AXIS));
            JLabel subjudul = new JLabel("Terminal Kasir Utama");
            subjudul.setFont(Tema.huruf(Font.PLAIN, 8.25f));
            subjudul.setForeground(Tema.TEKS_REDUP);
            blokMerek.add(merek);
            blokMerek.add(subjudul);
            blokMerek.setAlignmentY(CENTER_ALIGNMENT);
            panel.add(blokMerek);
            panel.add(Box.createHorizontalStrut(Tema.skala(10)));
            peran.setAlignmentY(CENTER_ALIGNMENT);
            panel.add(peran);
            if (sesi != null) {
                Chip chipSesi = new Chip("Sesi #" + sesi.getId() + " · Kasir: " + namaDepan(),
                        Ikon.KASIR, Tema.AKSEN_LEMBUT_TERANG, Tema.TEKS, null, Tema.AKSEN,
                        22, 9.5f, 12, 6);
                chipSesi.setAlignmentY(CENTER_ALIGNMENT);
                panel.add(Box.createHorizontalStrut(Tema.skala(10)));
                panel.add(chipSesi);
            }
        } else {
            panel.add(merek);
            panel.add(Box.createHorizontalStrut(Tema.skala(10)));
            panel.add(peran);
        }
        return panel;
    }

    private JPanel buatKanan() {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.X_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(Tema.skala(7), 0, 0, Tema.skala(21)));

        panel.add(new JLabel(Ikon.JAM.ikon(16, Tema.TEKS_LEMBUT)));
        panel.add(Box.createHorizontalStrut(Tema.skala(2)));
        panel.add(labelJam);
        panel.add(Box.createHorizontalStrut(Tema.skala(12)));

        if (modePos) {
            if (chipPrinter == null) {
                chipPrinter = new Chip("Memeriksa printer…", Ikon.PRINTER, Tema.PERMUKAAN,
                        Tema.TEKS_LEMBUT, Tema.GARIS, Tema.TEKS_LEMBUT, 22, 9f, 10, 6);
                deteksiPrinter();
            }
            chipPrinter.setAlignmentY(CENTER_ALIGNMENT);
            panel.add(chipPrinter);
            panel.add(Box.createHorizontalStrut(Tema.skala(12)));
        } else if (sesi != null) {
            Chip chipSesi = new Chip("Sesi #" + sesi.getId(), Ikon.KASIR,
                    Tema.AKSEN_LEMBUT_TERANG, Tema.TEKS, null, Tema.AKSEN, 22, 9.5f, 15, 8);
            panel.add(chipSesi);
            panel.add(Box.createHorizontalStrut(Tema.skala(17)));
        }

        TombolBulat keluar = new TombolBulat("Keluar", Ikon.KELUAR.ikon(15, Tema.TEKS),
                Tema.PERMUKAAN, Tema.TEKS, Tema.GARIS_KARTU, 9, 31, 10f, 0f);
        keluar.addActionListener(e -> aksiKeluar.run());
        panel.add(keluar);
        panel.setAlignmentY(CENTER_ALIGNMENT);
        return panel;
    }

    private String namaDepan() {
        String nama = pengguna.getNamaLengkap() == null ? "" : pengguna.getNamaLengkap().trim();
        int spasi = nama.indexOf(' ');
        return spasi > 0 ? nama.substring(0, spasi) : nama;
    }

    /**
     * Status printer nyata: printer bawaan bila ada, selain itu printer pertama yang terdaftar.
     * Tidak ada status palsu; bila kosong tampil "Printer tidak terdeteksi" (PLAN §3.5).
     */
    private void deteksiPrinter() {
        if (statusPrinter != null) {
            chipPrinter.setTeks(statusPrinter);
            return;
        }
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
                    statusPrinter = nama == null ? "Printer tidak terdeteksi" : nama;
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    statusPrinter = "Printer tidak terdeteksi";
                } catch (ExecutionException e) {
                    LOG.warning("Deteksi printer gagal: " + e.getCause());
                    statusPrinter = "Printer tidak terdeteksi";
                }
                chipPrinter.setTeks(statusPrinter);
            }
        }.execute();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(Tema.PERMUKAAN);
        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.setColor(Tema.GARIS_TERANG);
        g2.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
        g2.dispose();
    }
}
