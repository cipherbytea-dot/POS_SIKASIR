package com.sikasir.stok.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.concurrent.ExecutionException;

import javax.print.PrintService;
import javax.print.PrintServiceLookup;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;

import com.sikasir.stok.KonteksAplikasi;
import com.sikasir.stok.model.User;
import com.sikasir.stok.service.BackupService;
import com.sikasir.stok.service.LaporanService;
import com.sikasir.stok.service.MasterService;
import com.sikasir.stok.util.TanggalWaktu;

/**
 * L10 Pengaturan: Kelola Pengguna (PBKDF2), status printer nyata, backup & seeder demo,
 * dan info aplikasi (uang dalam sen integer).
 */
public class PanelPengaturan extends JPanel implements Layar {

    private final KonteksAplikasi konteks;
    private final User pengguna;

    private final ModelPengguna model = new ModelPengguna();
    private final JTable tabel = new JTable(model);
    private final JLabel infoPengguna = Ui.label("", false, 8.75f, Tema.TEKS_REDUP);
    private final KolomCari cariPengguna = new KolomCari("Cari username atau nama…", teks -> {
        kataPengguna = teks == null ? "" : teks.trim();
        muatPengguna();
    });
    private final JLabel statusPrinter = Ui.label("Memeriksa printer…", false, 9.5f, Tema.TEKS_LEMBUT);
    private final JLabel infoBackup = Ui.label("Belum pernah backup", false, 8.75f, Tema.TEKS_REDUP);
    private String kataPengguna = "";
    private int versiPengguna;

    public PanelPengaturan(KonteksAplikasi konteks, User pengguna) {
        this.konteks = konteks;
        this.pengguna = pengguna;
        setOpaque(false);
        setLayout(new BorderLayout());
        add(Ui.gulung(Ui.bungkusAtas(buatIsi())), BorderLayout.CENTER);
    }

    private JPanel buatIsi() {
        JPanel isi = Ui.transparan(null);
        isi.setLayout(new BoxLayout(isi, BoxLayout.Y_AXIS));
        isi.setBorder(BorderFactory.createEmptyBorder(Tema.skala(15), Tema.skala(20),
                Tema.skala(18), Tema.skala(20)));
        isi.add(buatKepala());
        isi.add(Ui.jarak(15));
        isi.add(buatKartuPengguna());
        isi.add(Ui.jarak(28));
        isi.add(buatBarisBawah());
        return isi;
    }

    private JPanel buatKepala() {
        JPanel kiri = Ui.transparan(null);
        kiri.setLayout(new BoxLayout(kiri, BoxLayout.Y_AXIS));
        kiri.add(Ui.kicker("Sistem & keamanan akun", Tema.TEKS_REDUP));
        kiri.add(Ui.label("Pengaturan & Kelola Pengguna", true, 18.75f, Tema.TEKS));
        JPanel kepala = Ui.transparan(new BorderLayout());
        kepala.add(kiri, BorderLayout.WEST);
        kepala.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(58)));
        return kepala;
    }

    private JPanel buatKartuPengguna() {
        PanelBulat kartu = new PanelBulat(12, Tema.PERMUKAAN, Tema.GARIS_KARTU);
        kartu.setLayout(new BorderLayout());
        JPanel isi = Ui.transparan(null);
        isi.setLayout(new BoxLayout(isi, BoxLayout.Y_AXIS));

        JPanel kepala = Ui.transparan(new BorderLayout());
        kepala.setBorder(BorderFactory.createEmptyBorder(Tema.skala(14), Tema.skala(18),
                Tema.skala(4), Tema.skala(18)));
        JPanel teks = Ui.transparan(null);
        teks.setLayout(new BoxLayout(teks, BoxLayout.Y_AXIS));
        teks.add(Ui.label("Kelola Pengguna", true, 13f, Tema.TEKS));
        teks.add(Ui.label("Akun seed awal wajib diganti sebelum operasional toko", false, 8.5f,
                Tema.TEKS_REDUP));
        TombolBulat tambah = new TombolBulat("Tambah Pengguna", Ikon.TAMBAH.ikon(14, Color.WHITE),
                Tema.AKSEN, Color.WHITE, null, 9, 32, 10f, 0f);
        tambah.addActionListener(e -> dialogTambahPengguna());
        cariPengguna.setPreferredSize(new Dimension(Tema.skala(214), Tema.skala(32)));
        cariPengguna.setMaximumSize(new Dimension(Tema.skala(214), Tema.skala(32)));
        JPanel kanan = Ui.transparan(null);
        kanan.setLayout(new BoxLayout(kanan, BoxLayout.X_AXIS));
        kanan.add(cariPengguna);
        kanan.add(Box.createHorizontalStrut(Tema.skala(9)));
        kanan.add(tambah);
        kepala.add(teks, BorderLayout.WEST);
        kepala.add(kanan, BorderLayout.EAST);

        Ui.gayaTabel(tabel, 38);
        tabel.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);
        tabel.getTableHeader().setFont(Tema.huruf(Font.BOLD, 9.75f));
        tabel.getTableHeader().setPreferredSize(new Dimension(0, Tema.skala(34)));
        int[] lebar = {169, 160, 203, 412, 202, 128};
        for (int i = 0; i < lebar.length; i++) {
            tabel.getColumnModel().getColumn(i).setPreferredWidth(Tema.skala(lebar[i]));
        }
        for (int i : new int[] {0, 1, 2, 3, 4}) {
            tabel.getColumnModel().getColumn(i).setHeaderRenderer(
                    new Ui.RendererHeader(SwingConstants.LEFT, 8, 8));
        }
        tabel.getColumnModel().getColumn(5).setHeaderRenderer(
                new Ui.RendererHeader(SwingConstants.RIGHT, 8, 12));
        tabel.getColumnModel().getColumn(0).setCellRenderer(new RendererUsername());
        tabel.getColumnModel().getColumn(2).setCellRenderer(new RendererPeran());
        tabel.getColumnModel().getColumn(4).setCellRenderer(new RendererStatus());
        tabel.getColumnModel().getColumn(5).setCellRenderer(new RendererAksi());
        tabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                popover(e);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                popover(e);
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                int baris = tabel.rowAtPoint(e.getPoint());
                int kolom = tabel.columnAtPoint(e.getPoint());
                if (baris >= 0 && kolom == 5) {
                    bukaAksi(model.penggunaDi(baris));
                }
            }

            private void popover(MouseEvent e) {
                if (!e.isPopupTrigger()) {
                    return;
                }
                int baris = tabel.rowAtPoint(e.getPoint());
                if (baris < 0) {
                    return;
                }
                tabel.setRowSelectionInterval(baris, baris);
                popoverPengguna(model.penggunaDi(baris)).show(tabel, e.getX(), e.getY());
            }
        });

        JScrollPane scroll = new JScrollPane(tabel);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Tema.PERMUKAAN);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_NEVER);
        JPanel tengah = Ui.transparan(new BorderLayout());
        tengah.setBorder(BorderFactory.createEmptyBorder(Tema.skala(6), 0, 0, 0));
        tengah.add(scroll, BorderLayout.CENTER);

        isi.add(kepala);
        isi.add(tengah);
        kartu.add(isi, BorderLayout.CENTER);
        kartu.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(167)));
        kartu.setPreferredSize(new Dimension(0, Tema.skala(167)));
        return kartu;
    }

    private JPanel buatBarisBawah() {
        JPanel baris = Ui.transparan(new GridLayout(1, 3, Tema.skala(17), 0));
        baris.add(buatKartuPrinter());
        baris.add(buatKartuBackup());
        baris.add(buatKartuInfo());
        baris.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(190)));
        baris.setPreferredSize(new Dimension(Tema.skala(1000), Tema.skala(190)));
        return baris;
    }

    private PanelBulat kartuKecil(String judul, Ikon ikon) {
        PanelBulat kartu = Ui.kartu(0);
        kartu.setLayout(new BorderLayout());
        kartu.setBorder(BorderFactory.createEmptyBorder(Tema.skala(21), Tema.skala(18),
                Tema.skala(29), Tema.skala(18)));
        JPanel isi = Ui.transparan(null);
        isi.setLayout(new BoxLayout(isi, BoxLayout.Y_AXIS));
        JLabel label = Ui.label(judul, true, 12.25f, Tema.TEKS);
        label.setIcon(ikon.ikon(15, Tema.AKSEN));
        label.setIconTextGap(Tema.skala(8));
        label.setAlignmentX(LEFT_ALIGNMENT);
        isi.add(label);
        kartu.add(isi, BorderLayout.CENTER);
        return kartu;
    }

    private JPanel buatKartuPrinter() {
        PanelBulat kartu = kartuKecil("Printer Sistem", Ikon.PRINTER);
        JPanel isi = (JPanel) kartu.getComponent(0);
        isi.add(Box.createVerticalStrut(Tema.skala(8)));
        JLabel sub = Ui.label("Deteksi perangkat cetak melalui PrintServiceLookup sistem operasi.",
                false, 8.5f, Tema.TEKS_REDUP);
        sub.setAlignmentX(LEFT_ALIGNMENT);
        isi.add(sub);
        isi.add(Box.createVerticalStrut(Tema.skala(14)));

        PanelBulat kotak = new PanelBulat(8, Tema.PERMUKAAN_LEMBUT, Tema.GARIS);
        kotak.setLayout(new BorderLayout());
        kotak.setBorder(BorderFactory.createEmptyBorder(Tema.skala(8), Tema.skala(11),
                Tema.skala(8), Tema.skala(11)));
        statusPrinter.setIcon(Ikon.PRINTER.ikon(14, Tema.TEKS_REDUP));
        statusPrinter.setIconTextGap(Tema.skala(7));
        kotak.add(statusPrinter, BorderLayout.CENTER);
        kotak.setAlignmentX(LEFT_ALIGNMENT);
        kotak.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(39)));
        isi.add(kotak);
        isi.add(Box.createVerticalStrut(Tema.skala(19)));

        TombolBulat pindai = new TombolBulat("Pindai Ulang Printer", null, Tema.PERMUKAAN,
                Tema.TEKS, Tema.GARIS, 9, 38, 9.5f, 0f);
        pindai.selebarInduk();
        pindai.addActionListener(e -> deteksiPrinter());
        isi.add(pindai);
        isi.add(Box.createVerticalGlue());
        return kartu;
    }

    private JPanel buatKartuBackup() {
        PanelBulat kartu = kartuKecil("Backup & Seeder Demo", Ikon.AWAN_NAIK);
        JPanel isi = (JPanel) kartu.getComponent(0);
        isi.add(Box.createVerticalStrut(Tema.skala(8)));
        JLabel sub = Ui.label("Salin satu berkas basis data SQLite ke folder backup lokal secara aman.",
                false, 8.5f, Tema.TEKS_REDUP);
        sub.setAlignmentX(LEFT_ALIGNMENT);
        isi.add(sub);
        isi.add(Box.createVerticalStrut(Tema.skala(12)));
        infoBackup.setAlignmentX(LEFT_ALIGNMENT);
        isi.add(infoBackup);

        TombolBulat backup = new TombolBulat("Buat Backup Sekarang", null, Tema.AKSEN,
                Color.WHITE, null, 9, 31, 9.5f, 0f);
        backup.selebarInduk();
        backup.addActionListener(e -> lakukanBackup());
        isi.add(backup);
        isi.add(Box.createVerticalStrut(Tema.skala(7)));

        TombolBulat seeder = new TombolBulat("Muat Data Demo", null, Tema.PERMUKAAN, Tema.TEKS,
                Tema.GARIS, 9, 31, 9.5f, 0f);
        seeder.selebarInduk();
        seeder.addActionListener(e -> muatDataDemo());
        isi.add(seeder);
        isi.add(Box.createVerticalGlue());
        return kartu;
    }

    private JPanel buatKartuInfo() {
        PanelBulat kartu = kartuKecil("Info Aplikasi", Ikon.INFO);
        JPanel isi = (JPanel) kartu.getComponent(0);
        isi.add(Box.createVerticalStrut(Tema.skala(10)));
        isi.add(barisInfo("Nama Aplikasi", "SIKASIR-STOK"));
        isi.add(Box.createVerticalStrut(Tema.skala(7)));
        isi.add(barisInfo("Versi", "v1.0.0"));
        isi.add(Box.createVerticalStrut(Tema.skala(7)));
        isi.add(barisInfo("Mode Penyimpanan", "SQLite Offline-First"));
        isi.add(Box.createVerticalGlue());
        JLabel catatan = Ui.label("Seluruh nilai uang disimpan dalam satuan integer.", false, 8.5f,
                Tema.TEKS_REDUP);
        catatan.setAlignmentX(LEFT_ALIGNMENT);
        isi.add(catatan);
        return kartu;
    }

    private JPanel barisInfo(String kiri, String kanan) {
        JPanel baris = Ui.transparan(new BorderLayout());
        baris.add(Ui.label(kiri, false, 9.5f, Tema.TEKS_LEMBUT), BorderLayout.WEST);
        baris.add(Ui.label(kanan, true, 9.5f, Tema.TEKS), BorderLayout.EAST);
        baris.setAlignmentX(LEFT_ALIGNMENT);
        baris.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(16)));
        return baris;
    }

    @Override
    public void muatUlang() {
        muatPengguna();
        muatBackup();
        deteksiPrinter();
    }

    /** Daftar pengguna mengikuti kolom cari (rubrik #2: modul Pengguna punya pencarian). */
    private void muatPengguna() {
        int versi = ++versiPengguna;
        new SwingWorker<List<MasterService.PenggunaRingkas>, Void>() {
            @Override
            protected List<MasterService.PenggunaRingkas> doInBackground() {
                return konteks.master().cariPengguna(kataPengguna);
            }

            @Override
            protected void done() {
                if (versi != versiPengguna) {
                    return;
                }
                try {
                    List<MasterService.PenggunaRingkas> pengguna = get();
                    model.setData(pengguna);
                    infoPengguna.setText("Menampilkan " + pengguna.size()
                            + " pengguna · ubah sandi/PIN per akun lewat kolom Aksi");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    infoPengguna.setText("Gagal memuat pengguna: " + pesan(e.getCause()));
                }
            }
        }.execute();
    }

    private void muatBackup() {
        new SwingWorker<LaporanService.JejakAudit, Void>() {
            @Override
            protected LaporanService.JejakAudit doInBackground() {
                return konteks.laporan().jejakAudit(50).stream()
                        .filter(a -> "BACKUP".equals(a.aksi())).findFirst().orElse(null);
            }

            @Override
            protected void done() {
                try {
                    LaporanService.JejakAudit backup = get();
                    if (backup == null) {
                        infoBackup.setText("Backup terakhir: belum pernah");
                    } else {
                        String waktu = backup.waktu();
                        String teks = waktu == null ? "—"
                                : TanggalWaktu.formatTanggalIndonesia(waktu.substring(0, 10))
                                + " · " + waktu.substring(11, Math.min(16, waktu.length()));
                        infoBackup.setText("Backup terakhir: " + teks);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    infoBackup.setText("Backup terakhir: gagal dibaca");
                }
            }
        }.execute();
    }

    private void deteksiPrinter() {
        statusPrinter.setText("Memeriksa printer…");
        statusPrinter.setForeground(Tema.TEKS_REDUP);
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() {
                PrintService bawaan = PrintServiceLookup.lookupDefaultPrintService();
                if (bawaan != null) {
                    return bawaan.getName();
                }
                PrintService[] semua = PrintServiceLookup.lookupPrintServices(null, null);
                return semua.length == 0 ? "Printer tidak terdeteksi" : semua[0].getName();
            }

            @Override
            protected void done() {
                try {
                    String nama = get();
                    statusPrinter.setText(nama);
                    statusPrinter.setForeground("Printer tidak terdeteksi".equals(nama)
                            ? Tema.TEKS_REDUP : Tema.SUKSES_TERANG);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    statusPrinter.setText("Printer tidak terdeteksi");
                    statusPrinter.setForeground(Tema.TEKS_REDUP);
                }
            }
        }.execute();
    }

    private void bukaAksi(MasterService.PenggunaRingkas target) {
        if (target == null) {
            return;
        }
        boolean pemilik = "PEMILIK".equals(target.role());
        if (pemilik) {
            dialogGantiSandi(target);
        } else {
            dialogResetPin(target);
        }
    }

    /** Aksi baris pengguna lewat popover (foto tidak menambah kolom baru). */
    private BarisPopoverAksi popoverPengguna(MasterService.PenggunaRingkas target) {
        BarisPopoverAksi popover = new BarisPopoverAksi();
        popover.tambah("Ubah Nama Lengkap", Ikon.PENSIL, null, () -> dialogUbahNama(target));
        if ("PEMILIK".equals(target.role())) {
            popover.tambah("Ganti Sandi (PBKDF2)", Ikon.PERISAI_CENTANG, null,
                    () -> dialogGantiSandi(target));
        } else {
            popover.tambah("Reset PIN (PBKDF2)", Ikon.PERISAI_CENTANG, null,
                    () -> dialogResetPin(target));
        }
        if (target.aktif()) {
            popover.tambah("Nonaktifkan Pengguna (Arsip)", Ikon.HAPUS, Tema.BAHAYA,
                    () -> ubahStatusPengguna(target, false));
        } else {
            popover.tambah("Aktifkan Pengguna Kembali", Ikon.CENTANG, null,
                    () -> ubahStatusPengguna(target, true));
        }
        return popover;
    }

    private void dialogUbahNama(MasterService.PenggunaRingkas target) {
        JTextField nama = new JTextField(target.namaLengkap());
        JPanel form = Ui.transparan(null);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.add(Ui.label("Nama lengkap", false, 9.5f, Tema.TEKS_LEMBUT));
        form.add(nama);
        form.add(Ui.jarak(4));
        form.add(Ui.label("Username dan peran tidak dapat diubah setelah akun dibuat.",
                false, 8.5f, Tema.TEKS_REDUP));
        if (JOptionPane.showConfirmDialog(this, form, "Ubah Nama · " + target.username(),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        new SwingWorker<MasterService.PenggunaRingkas, Void>() {
            @Override
            protected MasterService.PenggunaRingkas doInBackground() {
                return konteks.master().ubahPengguna(pengguna.getId(), target.id(), nama.getText());
            }

            @Override
            protected void done() {
                try {
                    get();
                    Toast.sukses(PanelPengaturan.this, "Nama pengguna diperbarui");
                    muatPengguna();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    Toast.galat(PanelPengaturan.this, pesan(e.getCause()));
                }
            }
        }.execute();
    }

    private void ubahStatusPengguna(MasterService.PenggunaRingkas target, boolean aktif) {
        String judul = aktif ? "Aktifkan Pengguna" : "Nonaktifkan Pengguna";
        String pesan = aktif
                ? "Aktifkan kembali akun \"" + target.username() + "\"?"
                : "Nonaktifkan akun \"" + target.username() + "\"?\nRiwayat transaksi tetap tersimpan.";
        int jawab = JOptionPane.showConfirmDialog(this, pesan, judul,
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (jawab != JOptionPane.YES_OPTION) {
            return;
        }
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                konteks.master().setPenggunaAktif(pengguna.getId(), target.id(), aktif);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    Toast.sukses(PanelPengaturan.this, "Akun " + target.username()
                            + (aktif ? " diaktifkan." : " dinonaktifkan (arsip)."));
                    muatPengguna();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    Toast.galat(PanelPengaturan.this, pesan(e.getCause()));
                }
            }
        }.execute();
    }

    private void dialogTambahPengguna() {
        JTextField username = new JTextField();
        JTextField nama = new JTextField();
        JComboBox<String> peran = new JComboBox<>(new String[] {"KASIR", "PEMILIK"});
        JPasswordField pin = new JPasswordField();
        JPasswordField sandi = new JPasswordField();
        JPanel form = Ui.transparan(null);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.add(Ui.label("Username", false, 9.5f, Tema.TEKS_LEMBUT));
        form.add(username);
        form.add(Ui.jarak(7));
        form.add(Ui.label("Nama Lengkap", false, 9.5f, Tema.TEKS_LEMBUT));
        form.add(nama);
        form.add(Ui.jarak(7));
        form.add(Ui.label("Peran", false, 9.5f, Tema.TEKS_LEMBUT));
        form.add(peran);
        form.add(Ui.jarak(7));
        form.add(Ui.label("PIN 6 digit", false, 9.5f, Tema.TEKS_LEMBUT));
        form.add(pin);
        form.add(Ui.jarak(7));
        form.add(Ui.label("Sandi Pemilik (wajib untuk peran PEMILIK)", false, 9.5f,
                Tema.TEKS_LEMBUT));
        form.add(sandi);
        int hasil = JOptionPane.showConfirmDialog(this, form, "Tambah Pengguna",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (hasil != JOptionPane.OK_OPTION) {
            return;
        }
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                konteks.master().tambahPengguna(pengguna.getId(), username.getText(), nama.getText(),
                        String.valueOf(peran.getSelectedItem()), pin.getPassword(),
                        sandi.getPassword());
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    Toast.sukses(PanelPengaturan.this, "Pengguna baru berhasil ditambahkan");
                    muatUlang();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    Toast.galat(PanelPengaturan.this, pesan(e.getCause()));
                }
            }
        }.execute();
    }

    private void dialogGantiSandi(MasterService.PenggunaRingkas target) {
        JPasswordField lama = new JPasswordField();
        JPasswordField baru = new JPasswordField();
        JPasswordField ulang = new JPasswordField();
        JPanel form = Ui.transparan(null);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.add(Ui.label("Sandi lama", false, 9.5f, Tema.TEKS_LEMBUT));
        form.add(lama);
        form.add(Ui.jarak(7));
        form.add(Ui.label("Sandi baru", false, 9.5f, Tema.TEKS_LEMBUT));
        form.add(baru);
        form.add(Ui.jarak(7));
        form.add(Ui.label("Ulangi sandi baru", false, 9.5f, Tema.TEKS_LEMBUT));
        form.add(ulang);
        if (JOptionPane.showConfirmDialog(this, form, "Ganti Sandi · " + target.username(),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        if (!java.util.Arrays.equals(baru.getPassword(), ulang.getPassword())) {
            Toast.galat(this, "Sandi baru dan ulangannya tidak sama.");
            return;
        }
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                konteks.auth().gantiSandi(target.id(), lama.getPassword(), baru.getPassword());
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    Toast.sukses(PanelPengaturan.this, "Sandi berhasil diperbarui");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    Toast.galat(PanelPengaturan.this, pesan(e.getCause()));
                }
            }
        }.execute();
    }

    private void dialogResetPin(MasterService.PenggunaRingkas target) {
        JPasswordField pin = new JPasswordField();
        JPasswordField ulang = new JPasswordField();
        JPanel form = Ui.transparan(null);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.add(Ui.label("PIN baru (6 digit)", false, 9.5f, Tema.TEKS_LEMBUT));
        form.add(pin);
        form.add(Ui.jarak(7));
        form.add(Ui.label("Ulangi PIN baru", false, 9.5f, Tema.TEKS_LEMBUT));
        form.add(ulang);
        if (JOptionPane.showConfirmDialog(this, form, "Reset PIN · " + target.username(),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        if (!java.util.Arrays.equals(pin.getPassword(), ulang.getPassword())) {
            Toast.galat(this, "PIN baru dan ulangannya tidak sama.");
            return;
        }
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                konteks.master().resetPin(pengguna.getId(), target.id(), pin.getPassword());
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    Toast.sukses(PanelPengaturan.this, "PIN berhasil direset");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    Toast.galat(PanelPengaturan.this, pesan(e.getCause()));
                }
            }
        }.execute();
    }

    private void lakukanBackup() {
        new SwingWorker<PathHolder, Void>() {
            @Override
            protected PathHolder doInBackground() {
                return new PathHolder(new BackupService().backupSekarang().toString());
            }

            @Override
            protected void done() {
                try {
                    PathHolder hasil = get();
                    Toast.sukses(PanelPengaturan.this, "Backup berhasil: " + hasil.path());
                    muatUlang();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    Toast.galat(PanelPengaturan.this, pesan(e.getCause()));
                }
            }
        }.execute();
    }

    private record PathHolder(String path) {
    }

    private void muatDataDemo() {
        int jawab = JOptionPane.showConfirmDialog(this,
                "Muat data demo hanya bila database masih kosong. Lanjutkan?",
                "Muat Data Demo", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (jawab != JOptionPane.YES_OPTION) {
            return;
        }
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                konteks.seeder().muatDataDemo();
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    Toast.sukses(PanelPengaturan.this, "Data demo berhasil dimuat");
                    muatUlang();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    Toast.galat(PanelPengaturan.this, pesan(e.getCause()));
                }
            }
        }.execute();
    }

    private static String pesan(Throwable t) {
        return t == null || t.getMessage() == null ? "kesalahan tidak diketahui" : t.getMessage();
    }

    private final class ModelPengguna extends AbstractTableModel {
        private final String[] kolom = {"Username", "Nama Lengkap", "Peran", "Autentikasi",
            "Status", "Aksi"};
        private List<MasterService.PenggunaRingkas> data = List.of();

        void setData(List<MasterService.PenggunaRingkas> dataBaru) {
            data = dataBaru;
            fireTableDataChanged();
        }

        MasterService.PenggunaRingkas penggunaDi(int baris) {
            return baris >= 0 && baris < data.size() ? data.get(baris) : null;
        }

        @Override
        public int getRowCount() {
            return data.size();
        }

        @Override
        public int getColumnCount() {
            return kolom.length;
        }

        @Override
        public String getColumnName(int kolom) {
            return this.kolom[kolom];
        }

        @Override
        public Object getValueAt(int baris, int kolom) {
            MasterService.PenggunaRingkas p = data.get(baris);
            return switch (kolom) {
                case 0 -> p.username();
                case 1 -> p.namaLengkap();
                case 2 -> "PEMILIK".equals(p.role()) ? "OWNER / PEMILIK" : p.role();
                case 3 -> "PEMILIK".equals(p.role()) ? "Password + PIN (PBKDF2)"
                        : "PIN 6 Digit (PBKDF2)";
                case 4 -> p.aktif() ? "Aktif" : "Nonaktif";
                case 5 -> "PEMILIK".equals(p.role()) ? "Ganti Sandi" : "Reset PIN";
                default -> "";
            };
        }

        @Override
        public boolean isCellEditable(int baris, int kolom) {
            return false;
        }
    }

    private static final class RendererUsername extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable tabel, Object nilai, boolean dipilih,
                boolean fokus, int baris, int kolom) {
            Component c = super.getTableCellRendererComponent(tabel, nilai, dipilih, fokus, baris, kolom);
            setFont(Tema.huruf(Font.BOLD, 10.25f));
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.GARIS_TABEL),
                    BorderFactory.createEmptyBorder(0, Tema.skala(8), 0, Tema.skala(8))));
            return c;
        }
    }

    private static final class RendererPeran extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable tabel, Object nilai, boolean dipilih,
                boolean fokus, int baris, int kolom) {
            JPanel wadah = Ui.transparan(new BorderLayout());
            String teks = String.valueOf(nilai);
            boolean pemilik = teks.startsWith("OWNER");
            Chip chip = pemilik
                    ? new Chip(teks, null, Tema.BIRU_LEMBUT, Tema.AKSEN, null, Tema.AKSEN, 20,
                            8.25f, 7, 3)
                    : new Chip(teks, null, Tema.ABU_LEMBUT, Tema.TEKS_LEMBUT, Tema.GARIS,
                            Tema.TEKS_LEMBUT, 20, 8.25f, 7, 3);
            return Ui.selChip(chip);
        }
    }

    private static final class RendererStatus extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable tabel, Object nilai, boolean dipilih,
                boolean fokus, int baris, int kolom) {
            JPanel wadah = Ui.transparan(new BorderLayout());
            String teks = String.valueOf(nilai);
            boolean aktif = "Aktif".equals(teks);
            Chip chip = aktif
                    ? new Chip(teks, Ikon.CENTANG, Tema.HIJAU_LEMBUT, Tema.SUKSES_TERANG,
                            Tema.HIJAU_GARIS, Tema.SUKSES_TERANG, 20, 8.25f, 7, 3)
                    : new Chip(teks, Ikon.SILANG, Tema.ABU_LEMBUT, Tema.TEKS_REDUP, Tema.GARIS,
                            Tema.TEKS_REDUP, 20, 8.25f, 7, 3);
            return Ui.selChip(chip);
        }
    }

    private static final class RendererAksi extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable tabel, Object nilai, boolean dipilih,
                boolean fokus, int baris, int kolom) {
            TombolBulat tombol = new TombolBulat(String.valueOf(nilai), null, Tema.PERMUKAAN,
                    Tema.TEKS, Tema.GARIS, 8, 23, 8.5f, 0f);
            return Ui.selKanan(tombol);
        }
    }
}
