package com.sikasir.stok.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;

import com.sikasir.stok.KonteksAplikasi;
import com.sikasir.stok.model.Kategori;
import com.sikasir.stok.model.User;

/**
 * Panel CRUD + cari Kategori (F4.4, rubrik #2). Dibuka dari tombol "Kategori" pada layar
 * Master Data; memakai komponen tabel, pencarian, chip warna, dan popover yang sama dengan foto.
 */
public class PanelKategori extends JPanel implements Layar {

    private final KonteksAplikasi konteks;
    private final User pengguna;
    private final Consumer<String> navigasi;

    private final KolomCari cari = new KolomCari("Cari nama kategori…", teks -> {
        kataCari = teks == null ? "" : teks.trim();
        muatData();
    });
    private final ModelKategori model = new ModelKategori();
    private final JTable tabel = new JTable(model);
    private final JLabel info = Ui.label(" ", false, 8.75f, Tema.TEKS_REDUP);
    private int versiMuat;
    private String kataCari = "";
    private List<Kategori> daftar = List.of();

    public PanelKategori(KonteksAplikasi konteks, User pengguna, Consumer<String> navigasi) {
        this.konteks = konteks;
        this.pengguna = pengguna;
        this.navigasi = navigasi;
        setOpaque(false);
        setLayout(new BorderLayout());
        add(Ui.gulung(Ui.bungkusAtas(buatIsi())), BorderLayout.CENTER);
    }

    private JPanel buatIsi() {
        JPanel isi = Ui.transparan(null);
        isi.setLayout(new BoxLayout(isi, BoxLayout.Y_AXIS));
        isi.setBorder(BorderFactory.createEmptyBorder(Tema.skala(16), Tema.skala(20),
                Tema.skala(18), Tema.skala(14)));

        TombolBulat kembali = new TombolBulat("Kembali", Ikon.PANAH_KIRI.ikon(14, Tema.TEKS),
                Tema.PERMUKAAN, Tema.TEKS, Tema.GARIS, 10, 32, 10.5f, 0f);
        kembali.addActionListener(e -> navigasi.accept("Master Data"));
        TombolBulat tambah = new TombolBulat("Tambah Kategori", Ikon.TAMBAH.ikon(14, Color.WHITE),
                Tema.AKSEN, Color.WHITE, null, 10, 32, 10.5f, 0f);
        tambah.setPreferredSize(new Dimension(tambah.getPreferredSize().width + Tema.skala(14),
                tambah.getPreferredSize().height));
        tambah.setMaximumSize(tambah.getPreferredSize());
        tambah.addActionListener(e -> bukaForm(null));
        JPanel aksi = Ui.baris(kembali, Box.createHorizontalStrut(Tema.skala(10)), tambah);
        JPanel kepala = Ui.judulLayar("Master data · kategori", "Kategori Produk", aksi);
        kepala.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(64)));
        isi.add(kepala);
        isi.add(Ui.jarak(17));
        isi.add(buatFilter());
        isi.add(Ui.jarak(19));
        isi.add(buatTabel());
        return isi;
    }

    private JPanel buatFilter() {
        PanelBulat kartu = Ui.kartu(8);
        kartu.setLayout(new BorderLayout());
        kartu.setPreferredSize(new Dimension(Tema.skala(1000), Tema.skala(60)));
        kartu.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(60)));

        JPanel kiri = Ui.transparan(null);
        kiri.setLayout(new BoxLayout(kiri, BoxLayout.X_AXIS));
        cari.setPreferredSize(new Dimension(Tema.skala(348), Tema.skala(36)));
        cari.setMaximumSize(new Dimension(Tema.skala(348), Tema.skala(36)));
        kiri.add(Box.createHorizontalStrut(Tema.skala(5)));
        kiri.add(cari);
        kartu.add(kiri, BorderLayout.WEST);
        kartu.add(Ui.label("Urutan kecil tampil lebih dulu pada chip POS.",
                false, 8.75f, Tema.TEKS_REDUP), BorderLayout.EAST);
        return kartu;
    }

    private JPanel buatTabel() {
        PanelBulat kartu = new PanelBulat(12, Tema.PERMUKAAN, Tema.GARIS_KARTU);
        kartu.setLayout(new BorderLayout());
        Ui.gayaTabel(tabel, 44);
        tabel.setFont(Tema.huruf(Font.PLAIN, 10.5f));
        tabel.getTableHeader().setPreferredSize(new Dimension(0, Tema.skala(40)));
        tabel.getTableHeader().setBackground(Tema.PERMUKAAN_LEMBUT);
        String[] kolom = {"Kategori", "Urutan", "Status", "Aksi"};
        model.setKolom(kolom);
        int[] lebar = {620, 180, 200, 40};
        for (int i = 0; i < lebar.length; i++) {
            tabel.getColumnModel().getColumn(i).setPreferredWidth(Tema.skala(lebar[i]));
        }
        tabel.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        Ui.RendererHeader headerKiri = new Ui.RendererHeader(SwingConstants.LEFT, 6, 6, 10.25f,
                Tema.PERMUKAAN_LEMBUT);
        for (int k : new int[]{0, 1, 2, 3}) {
            tabel.getColumnModel().getColumn(k).setHeaderRenderer(headerKiri);
        }
        tabel.getColumnModel().getColumn(0).setCellRenderer(new RendererKategori());
        tabel.getColumnModel().getColumn(1).setCellRenderer(new Ui.RendererBaris(6, 8));
        tabel.getColumnModel().getColumn(2).setCellRenderer(new RendererStatus());
        tabel.getColumnModel().getColumn(3).setCellRenderer(new RendererAksi());
        tabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                tampilkanPopover(e);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                tampilkanPopover(e);
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                int baris = tabel.rowAtPoint(e.getPoint());
                if (baris < 0) {
                    return;
                }
                int kolom = tabel.columnAtPoint(e.getPoint());
                if (kolom == 3 || e.getClickCount() == 2) {
                    bukaForm(model.kategoriDi(baris));
                }
            }

            private void tampilkanPopover(MouseEvent e) {
                if (!e.isPopupTrigger()) {
                    return;
                }
                int baris = tabel.rowAtPoint(e.getPoint());
                if (baris < 0) {
                    return;
                }
                tabel.setRowSelectionInterval(baris, baris);
                popoverKategori(model.kategoriDi(baris)).show(tabel, e.getX(), e.getY());
            }
        });

        JScrollPane scroll = new JScrollPane(tabel);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Tema.PERMUKAAN);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_NEVER);
        kartu.add(scroll, BorderLayout.CENTER);
        kartu.add(buatKaki(), BorderLayout.SOUTH);
        kartu.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(406)));
        kartu.setPreferredSize(new Dimension(0, Tema.skala(406)));
        return kartu;
    }

    private JPanel buatKaki() {
        JPanel kaki = Ui.panelBawahBulat(12, Tema.PERMUKAAN_LEMBUT);
        kaki.setLayout(new BorderLayout());
        kaki.setBorder(BorderFactory.createEmptyBorder(Tema.skala(11), Tema.skala(14),
                Tema.skala(11), Tema.skala(18)));
        kaki.add(info, BorderLayout.WEST);
        return kaki;
    }

    private BarisPopoverAksi popoverKategori(Kategori k) {
        BarisPopoverAksi popover = new BarisPopoverAksi();
        popover.tambah("Ubah Data Kategori", Ikon.PENSIL, null, () -> bukaForm(k));
        if (k.isAktif()) {
            popover.tambah("Nonaktifkan Kategori (Arsip)", Ikon.HAPUS, Tema.BAHAYA,
                    () -> ubahStatus(k, false));
        } else {
            popover.tambah("Aktifkan Kategori Kembali", Ikon.CENTANG, null,
                    () -> ubahStatus(k, true));
        }
        return popover;
    }

    private void ubahStatus(Kategori k, boolean aktif) {
        String judul = aktif ? "Aktifkan Kategori" : "Nonaktifkan Kategori";
        String pesan = aktif
                ? "Aktifkan kembali \"" + k.getNama() + "\"?"
                : "Nonaktifkan \"" + k.getNama() + "\"?\nProduk lama tetap menyimpan kategorinya.";
        int jawab = JOptionPane.showConfirmDialog(this, pesan, judul,
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (jawab != JOptionPane.YES_OPTION) {
            return;
        }
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                konteks.master().setKategoriAktif(pengguna.getId(), k.getId(), aktif);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    Toast.sukses(PanelKategori.this, "Kategori " + k.getNama()
                            + (aktif ? " diaktifkan." : " dinonaktifkan (arsip)."));
                    muatData();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    Toast.galat(PanelKategori.this, pesan(e.getCause()));
                }
            }
        }.execute();
    }

    private void bukaForm(Kategori k) {
        int saran = daftar.stream().mapToInt(Kategori::getUrutan).max().orElse(-1) + 1;
        new DialogKategori(this, konteks, pengguna, k, saran, this::muatData).setVisible(true);
    }

    private void muatData() {
        int versi = ++versiMuat;
        new SwingWorker<List<Kategori>, Void>() {
            @Override
            protected List<Kategori> doInBackground() {
                return konteks.master().cariKategori(kataCari);
            }

            @Override
            protected void done() {
                if (versi != versiMuat) {
                    return;
                }
                try {
                    daftar = get();
                    model.setData(daftar);
                    long aktif = daftar.stream().filter(Kategori::isAktif).count();
                    info.setText("Menampilkan " + daftar.size() + " kategori · " + aktif
                            + " aktif · ubah data lewat kolom Aksi");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    info.setText("Gagal memuat kategori: " + pesan(e.getCause()));
                }
            }
        }.execute();
    }

    @Override
    public void muatUlang() {
        muatData();
    }

    private static String pesan(Throwable t) {
        return t == null || t.getMessage() == null ? "kesalahan tidak diketahui" : t.getMessage();
    }

    private static final class ModelKategori extends AbstractTableModel {

        private String[] kolom = {"Kategori", "Urutan", "Status", "Aksi"};
        private List<Kategori> data = List.of();

        void setKolom(String[] kolomBaru) {
            kolom = kolomBaru;
        }

        void setData(List<Kategori> dataBaru) {
            data = dataBaru;
            fireTableDataChanged();
        }

        Kategori kategoriDi(int baris) {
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
            return kolom == 2 ? Kategori.class : String.class;
        }

        @Override
        public boolean isCellEditable(int baris, int kolom) {
            return false;
        }

        @Override
        public Object getValueAt(int baris, int kolom) {
            Kategori k = data.get(baris);
            return switch (kolom) {
                case 0 -> k.getNama();
                case 1 -> String.valueOf(k.getUrutan());
                case 2 -> k;
                default -> "";
            };
        }
    }

    private static final class RendererKategori extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable tabel, Object nilai, boolean dipilih,
                                                       boolean fokus, int baris, int kolom) {
            String nama = nilai == null ? "" : String.valueOf(nilai);
            JLabel label = Ui.label(nama, false, 10.5f, Tema.TEKS);
            int indeks = tabel.convertRowIndexToModel(baris);
            if (tabel.getModel() instanceof ModelKategori m && indeks < m.getRowCount()) {
                Kategori k = m.kategoriDi(indeks);
                label.setIcon(KartuKPI.titik(
                        Ui.dariHex(k.getWarnaHex(), Tema.TEKS_REDUP), 8));
                label.setIconTextGap(Tema.skala(7));
            }
            label.setOpaque(true);
            label.setBackground(dipilih ? Tema.BIRU_LEMBUT : Tema.PERMUKAAN);
            label.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.GARIS_TABEL),
                    BorderFactory.createEmptyBorder(0, Tema.skala(6), 0, Tema.skala(8))));
            return label;
        }
    }

    private static final class RendererStatus extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable tabel, Object nilai, boolean dipilih,
                                                       boolean fokus, int baris, int kolom) {
            Kategori k = (Kategori) nilai;
            boolean aktif = k != null && k.isAktif();
            Chip chip = new Chip(aktif ? "Aktif" : "Nonaktif",
                    aktif ? Ikon.CENTANG : Ikon.SILANG,
                    aktif ? Tema.HIJAU_LEMBUT : Tema.ABU_LEMBUT,
                    aktif ? Tema.SUKSES_TERANG : Tema.TEKS_REDUP,
                    aktif ? Tema.HIJAU_GARIS : Tema.GARIS,
                    aktif ? Tema.SUKSES_TERANG : Tema.TEKS_REDUP, 19, 9f, 7, 4);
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
                    BorderFactory.createEmptyBorder(0, Tema.skala(6), 0, Tema.skala(8))));
            return panel;
        }
    }

    private static final class RendererAksi extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable tabel, Object nilai, boolean dipilih,
                                                       boolean fokus, int baris, int kolom) {
            JLabel label = new JLabel(Ikon.PENSIL.ikon(14, Tema.TEKS_LEMBUT));
            label.setHorizontalAlignment(SwingConstants.CENTER);
            label.setOpaque(true);
            label.setBackground(dipilih ? Tema.BIRU_LEMBUT : Tema.PERMUKAAN);
            label.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            label.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.GARIS_TABEL));
            return label;
        }
    }
}
