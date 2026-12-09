package com.sikasir.stok.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutionException;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;

import com.sikasir.stok.KonteksAplikasi;
import com.sikasir.stok.model.Penjualan;
import com.sikasir.stok.model.SesiKasir;
import com.sikasir.stok.model.User;
import com.sikasir.stok.service.MasterService;
import com.sikasir.stok.service.SesiService;

/**
 * Dialog "Riwayat Shift" (keputusan K1, F4.4): ringkasan sesi terminal yang sedang berjalan
 * beserta daftar struk sesi AKTIF. Data hanya dibaca; void tetap dijaga PIN Pemilik.
 */
public class DialogRiwayatShift extends JDialog {

    private final KonteksAplikasi konteks;
    private final User pengguna;
    private final Runnable setelahBerubah;

    private final JLabel subjudul = Ui.label("Memuat ringkasan sesi…", false, 8.75f, Tema.TEKS_REDUP);
    private final JLabel nilaiModal = nilai();
    private final JLabel nilaiTunai = nilai();
    private final JLabel nilaiSeharusnya = nilai();
    private final JLabel info = Ui.label(" ", false, 8.75f, Tema.TEKS_REDUP);
    private final ModelStruk model = new ModelStruk();
    private final JTable tabel = new JTable(model);
    private SesiKasir sesi;

    public DialogRiwayatShift(Component induk, KonteksAplikasi konteks, User pengguna,
                              Runnable setelahBerubah) {
        super(indukWindow(induk), "Riwayat Shift", ModalityType.APPLICATION_MODAL);
        this.konteks = konteks;
        this.pengguna = pengguna;
        this.setelahBerubah = setelahBerubah;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke("ESCAPE"), javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW);
        setContentPane(buatIsi());
        pack();
        setMinimumSize(new Dimension(Tema.skala(660), Tema.skala(480)));
        setResizable(false);
        setLocationRelativeTo(induk);
        muatData();
    }

    private static JLabel nilai() {
        return Ui.label("—", true, 12.5f, Tema.TEKS);
    }

    private JPanel buatIsi() {
        JPanel akar = new JPanel(new BorderLayout());
        akar.setBackground(Tema.PERMUKAAN);
        akar.setBorder(BorderFactory.createEmptyBorder(Tema.skala(18), Tema.skala(20),
                Tema.skala(18), Tema.skala(20)));

        JPanel kepala = Ui.transparan(new BorderLayout(Tema.skala(11), 0));
        kepala.add(tile(), BorderLayout.WEST);
        JPanel teks = Ui.transparan(null);
        teks.setLayout(new BoxLayout(teks, BoxLayout.Y_AXIS));
        teks.add(Ui.label("Riwayat Shift", true, 13.5f, Tema.TEKS));
        teks.add(subjudul);
        kepala.add(teks, BorderLayout.CENTER);
        akar.add(kepala, BorderLayout.NORTH);

        JPanel tengah = Ui.transparan(null);
        tengah.setLayout(new BoxLayout(tengah, BoxLayout.Y_AXIS));
        tengah.setBorder(BorderFactory.createEmptyBorder(Tema.skala(16), 0, 0, 0));
        JPanel ringkas = Ui.transparan(new java.awt.GridLayout(1, 3, Tema.skala(10), 0));
        ringkas.add(kartuRingkas("Modal Awal Laci", nilaiModal));
        ringkas.add(kartuRingkas("Tunai Penjualan", nilaiTunai));
        ringkas.add(kartuRingkas("Saldo Seharusnya", nilaiSeharusnya));
        ringkas.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(62)));
        tengah.add(ringkas);
        tengah.add(Box.createVerticalStrut(Tema.skala(14)));
        tengah.add(buatTabel());
        akar.add(tengah, BorderLayout.CENTER);

        TombolBulat tutup = new TombolBulat("Tutup", null, Tema.PERMUKAAN, Tema.TEKS_LEMBUT,
                Tema.GARIS, 9, 38, 10f, 0f);
        tutup.selebarInduk();
        tutup.addActionListener(e -> dispose());
        JPanel kaki = Ui.transparan(new BorderLayout());
        kaki.setBorder(BorderFactory.createEmptyBorder(Tema.skala(16), 0, 0, 0));
        kaki.add(info, BorderLayout.NORTH);
        JPanel bungkus = Ui.transparan(new BorderLayout());
        bungkus.setBorder(BorderFactory.createEmptyBorder(Tema.skala(9), 0, 0, 0));
        bungkus.add(tutup, BorderLayout.CENTER);
        kaki.add(bungkus, BorderLayout.CENTER);
        akar.add(kaki, BorderLayout.SOUTH);
        Ui.rataKiri(tengah);
        return akar;
    }

    private JPanel tile() {
        PanelBulat tile = new PanelBulat(9, Tema.AKSEN_LEMBUT, null);
        tile.setLayout(new BorderLayout());
        tile.setPreferredSize(new Dimension(Tema.skala(34), Tema.skala(34)));
        JLabel gambar = new JLabel(Ikon.JAM.ikon(18, Tema.AKSEN));
        gambar.setHorizontalAlignment(JLabel.CENTER);
        tile.add(gambar, BorderLayout.CENTER);
        return tile;
    }

    private JPanel kartuRingkas(String judul, JLabel nilaiLabel) {
        PanelBulat kartu = new PanelBulat(9, Tema.PERMUKAAN_LEMBUT, Tema.GARIS);
        kartu.setLayout(new BoxLayout(kartu, BoxLayout.Y_AXIS));
        kartu.setBorder(BorderFactory.createEmptyBorder(Tema.skala(9), Tema.skala(12),
                Tema.skala(9), Tema.skala(12)));
        kartu.add(Ui.label(judul, false, 8.25f, Tema.TEKS_REDUP));
        kartu.add(Box.createVerticalStrut(Tema.skala(3)));
        kartu.add(nilaiLabel);
        Ui.rataKiri(kartu);
        return kartu;
    }

    private JPanel buatTabel() {
        PanelBulat kartu = new PanelBulat(10, Tema.PERMUKAAN, Tema.GARIS_KARTU);
        kartu.setLayout(new BorderLayout());
        Ui.gayaTabel(tabel, 34);
        tabel.getTableHeader().setPreferredSize(new Dimension(0, Tema.skala(30)));
        tabel.getTableHeader().setBackground(Tema.PERMUKAAN_LEMBUT);
        String[] kolom = {"No", "Waktu", "Total", "Status"};
        model.setKolom(kolom);
        int[] lebar = {190, 170, 190, 120};
        for (int i = 0; i < lebar.length; i++) {
            tabel.getColumnModel().getColumn(i).setPreferredWidth(Tema.skala(lebar[i]));
        }
        tabel.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        Ui.RendererHeader header = new Ui.RendererHeader(SwingConstants.LEFT, 10, 8, 9.75f,
                Tema.PERMUKAAN_LEMBUT);
        for (int i = 0; i < kolom.length; i++) {
            tabel.getColumnModel().getColumn(i).setHeaderRenderer(header);
        }
        tabel.getColumnModel().getColumn(0).setCellRenderer(new Ui.RendererBaris(10, 8));
        tabel.getColumnModel().getColumn(1).setCellRenderer(new Ui.RendererBaris(10, 8));
        tabel.getColumnModel().getColumn(2).setCellRenderer(new Ui.RendererAngka(10, 8));
        tabel.getColumnModel().getColumn(3).setCellRenderer(new RendererStatus());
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
                if (baris >= 0 && e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    lihatStruk(model.penjualanDi(baris));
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
                Penjualan p = model.penjualanDi(baris);
                BarisPopoverAksi aksi = new BarisPopoverAksi();
                aksi.tambah("Lihat Detail Struk", Ikon.STRUK, null, () -> lihatStruk(p));
                aksi.tambah("Cetak Ulang Struk", Ikon.PRINTER, null, () -> lihatStruk(p));
                if (pengguna != null && "PEMILIK".equals(pengguna.getRole())) {
                    aksi.tambah("Void Transaksi (PIN Pemilik)", Ikon.HAPUS, Tema.BAHAYA, () -> {
                        if (!"LUNAS".equals(p.getStatus())) {
                            Toast.peringatan(DialogRiwayatShift.this, "Transaksi "
                                    + Ui.nomorTrx(p.getId()) + " sudah VOID.");
                            return;
                        }
                        new DialogVoidPIN(DialogRiwayatShift.this, konteks, pengguna, p)
                                .setVisible(true);
                        muatData();
                    });
                }
                aksi.show(tabel, e.getX(), e.getY());
            }
        });

        JScrollPane scroll = new JScrollPane(tabel);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Tema.PERMUKAAN);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setPreferredSize(new Dimension(0, Tema.skala(230)));
        kartu.add(scroll, BorderLayout.CENTER);
        kartu.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(230)));
        kartu.setPreferredSize(new Dimension(Tema.skala(620), Tema.skala(230)));
        return kartu;
    }

    private void lihatStruk(Penjualan p) {
        new DialogStruk(this, konteks, pengguna, p.getId(), () -> {
            muatData();
            if (setelahBerubah != null) {
                setelahBerubah.run();
            }
        }).setVisible(true);
    }

    private void muatData() {
        new SwingWorker<Data, Void>() {
            @Override
            protected Data doInBackground() {
                SesiKasir aktif = konteks.sesi().sesiAktif();
                if (aktif == null) {
                    return new Data(null, null, null, List.of());
                }
                SesiService.RingkasanRekonsiliasi ringkas = konteks.sesi().pratinjau(null);
                String kasir = konteks.master().cariPengguna("").stream()
                        .filter(u -> u.id() == aktif.getDibukaOlehUserId())
                        .map(MasterService.PenggunaRingkas::namaLengkap)
                        .findFirst().orElse("—");
                List<Penjualan> penjualan = new ArrayList<>(
                        konteks.penjualan().riwayatSesi(aktif.getId()));
                Collections.reverse(penjualan);
                return new Data(aktif, ringkas, kasir, penjualan);
            }

            @Override
            protected void done() {
                try {
                    Data data = get();
                    sesi = data.sesi();
                    model.setData(data.penjualan());
                    if (data.sesi() == null) {
                        subjudul.setText("Tidak ada sesi kas AKTIF saat ini.");
                        nilaiModal.setText("—");
                        nilaiTunai.setText("—");
                        nilaiSeharusnya.setText("—");
                        info.setText("Buka sesi kas dari layar Tutup Kasir untuk mulai berjualan.");
                        return;
                    }
                    subjudul.setText("Sesi " + PanelStruk.nomorSesi(data.sesi().getId())
                            + " · " + data.kasir() + " · dibuka "
                            + jam(data.sesi().getMulai()));
                    nilaiModal.setText(Ui.rupiah(data.ringkas().modalAwal()));
                    nilaiTunai.setText(Ui.rupiah(data.ringkas().tunaiPenjualan()));
                    nilaiSeharusnya.setText(Ui.rupiah(data.ringkas().saldoSeharusnya()));
                    long total = data.penjualan().stream()
                            .filter(p -> "LUNAS".equals(p.getStatus()))
                            .mapToLong(Penjualan::getTotal).sum();
                    info.setText(data.penjualan().size() + " struk pada sesi ini · total LUNAS "
                            + Ui.rupiah(total) + " · klik dua kali untuk melihat struk.");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    subjudul.setText("Gagal memuat riwayat shift.");
                    info.setText(pesan(e.getCause()));
                }
            }
        }.execute();
    }

    private static String jam(String waktu) {
        if (waktu == null) {
            return "—";
        }
        return waktu.length() >= 16 ? waktu.substring(11, 16) : waktu;
    }

    private record Data(SesiKasir sesi, SesiService.RingkasanRekonsiliasi ringkas, String kasir,
                        List<Penjualan> penjualan) {
    }

    private static java.awt.Window indukWindow(Component induk) {
        if (induk instanceof java.awt.Window w) {
            return w;
        }
        return induk == null ? null : SwingUtilities.getWindowAncestor(induk);
    }

    private static String pesan(Throwable t) {
        return t == null || t.getMessage() == null ? "kesalahan tidak diketahui" : t.getMessage();
    }

    private static final class ModelStruk extends AbstractTableModel {

        private String[] kolom = {"No", "Waktu", "Total", "Status"};
        private List<Penjualan> data = List.of();

        void setKolom(String[] kolomBaru) {
            kolom = kolomBaru;
        }

        void setData(List<Penjualan> dataBaru) {
            data = dataBaru;
            fireTableDataChanged();
        }

        Penjualan penjualanDi(int baris) {
            return data.get(baris);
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
        public Class<?> getColumnClass(int kolom) {
            return switch (kolom) {
                case 3 -> Penjualan.class;
                default -> String.class;
            };
        }

        @Override
        public boolean isCellEditable(int baris, int kolom) {
            return false;
        }

        @Override
        public Object getValueAt(int baris, int kolom) {
            Penjualan p = data.get(baris);
            return switch (kolom) {
                case 0 -> Ui.nomorTrx(p.getId());
                case 1 -> jam(p.getWaktu());
                case 2 -> Ui.rupiah(p.getTotal());
                case 3 -> p;
                default -> "";
            };
        }
    }

    private static final class RendererStatus extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable tabel, Object nilai, boolean dipilih,
                                                       boolean fokus, int baris, int kolom) {
            Penjualan p = (Penjualan) nilai;
            boolean lunas = p != null && "LUNAS".equals(p.getStatus());
            Chip chip = new Chip(lunas ? "Lunas" : "Void",
                    lunas ? Ikon.CENTANG : Ikon.SILANG,
                    lunas ? Tema.HIJAU_LEMBUT : Tema.MERAH_LEMBUT,
                    lunas ? Tema.SUKSES_TERANG : Tema.BAHAYA,
                    lunas ? Tema.HIJAU_GARIS : Tema.MERAH_GARIS,
                    lunas ? Tema.SUKSES_TERANG : Tema.BAHAYA, 19, 9f, 7, 4);
            JPanel panel = Ui.transparan(new GridBagLayout());
            java.awt.GridBagConstraints kendala = new java.awt.GridBagConstraints();
            kendala.gridx = 0;
            kendala.weightx = 1;
            kendala.weighty = 1;
            kendala.anchor = java.awt.GridBagConstraints.WEST;
            panel.add(chip, kendala);
            if (dipilih) {
                panel.setOpaque(true);
                panel.setBackground(Tema.BIRU_LEMBUT);
            }
            panel.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.GARIS_TABEL),
                    BorderFactory.createEmptyBorder(0, Tema.skala(10), 0, Tema.skala(8))));
            return panel;
        }
    }
}
