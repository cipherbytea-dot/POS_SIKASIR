package com.sikasir.stok.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;

import com.sikasir.stok.KonteksAplikasi;
import com.sikasir.stok.model.Produk;
import com.sikasir.stok.model.User;
import com.sikasir.stok.service.LaporanService;
import com.sikasir.stok.service.OpnameService;

/** L06 Stock Opname & Audit Log: koreksi stok fisik satu produk + riwayat audit append-only. */
public class PanelOpname extends JPanel implements Layar {

    private final KonteksAplikasi konteks;
    private final User pengguna;

    private final JComboBox<String> pilihProduk = new JComboBox<>();
    private final JTextField stokFisik = new JTextField();
    private final JLabel labelSelisih = Ui.label("Selisih belum dihitung", true, 9.5f, Tema.TEKS_REDUP);
    private final JLabel labelKerugian = Ui.label("Isi stok fisik untuk melihat dampak", true, 14f,
            Tema.TEKS_REDUP);
    private final PanelBulat kotakSelisih = new PanelBulat(8, Tema.ABU_LEMBUT, Tema.GARIS);
    private final TombolBulat tombolSimpan;
    private final ModelAudit modelAudit = new ModelAudit();
    private final JTable tabelAudit = new JTable(modelAudit);

    private List<Produk> produk = List.of();
    private boolean sedangMemuat;

    public PanelOpname(KonteksAplikasi konteks, User pengguna) {
        this.konteks = konteks;
        this.pengguna = pengguna;
        setOpaque(false);
        setLayout(new BorderLayout());
        tombolSimpan = new TombolBulat("Simpan Opname", Ikon.PAPAN_CENTANG.ikon(14, Color.WHITE),
                Tema.AKSEN, Color.WHITE, null, 8, 32, 10f, 0f);
        tombolSimpan.addActionListener(e -> simpan());
        add(Ui.gulung(buatIsi()), BorderLayout.CENTER);
    }

    private JPanel buatIsi() {
        JPanel isi = Ui.transparan(null);
        isi.setLayout(new BoxLayout(isi, BoxLayout.Y_AXIS));
        isi.setBorder(BorderFactory.createEmptyBorder(Tema.skala(16), Tema.skala(20),
                Tema.skala(18), Tema.skala(20)));

        JPanel kepala = Ui.judulLayar("Penyesuaian stok & jejak audit", "Stock Opname & Audit Log",
                tombolSimpan);
        // Tinggi kepala mengikuti jarak judul→kartu pada foto acuan (22 px), bukan 30 px.
        kepala.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(54)));
        isi.add(kepala);
        isi.add(Ui.jarak(4));
        isi.add(buatForm());
        isi.add(Ui.jarak(18));
        isi.add(buatAudit());
        return isi;
    }

    private JPanel buatForm() {
        PanelBulat kartu = Ui.kartu(14);
        kartu.setBorder(BorderFactory.createEmptyBorder(Tema.skala(19), Tema.skala(18),
                Tema.skala(19), Tema.skala(18)));
        kartu.setLayout(new GridBagLayout());

        // Sela antar kolom mengikuti foto acuan: 20 px setelah combo dan 14 px setelah Stok
        // Fisik; kolom Dampak selebar kolom Stok Fisik (foto: 296 px).
        int[] sela = {20, 14};
        int[] bobot = {51, 22, 27};
        // Foto acuan tidak memberi judul "Dampak" di atas kotak selisih.
        String[] judul = {"Pilih Produk", "Stok Fisik (Pcs)"};

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        for (int i = 0; i < judul.length; i++) {
            gbc.gridx = i;
            gbc.weightx = bobot[i];
            gbc.insets = new Insets(0, 0, Tema.skala(5), Tema.skala(sela[i]));
            kartu.add(Ui.label(judul[i], true, 9.75f, Tema.TEKS), gbc);
        }

        gbc.gridy = 1;
        // Isian dipusatkan dalam barisnya agar tidak terdorong ke bawah oleh kotak Dampak
        // yang lebih tinggi (foto acuan: combo & Stok Fisik sejajar tengah kotak selisih).
        gbc.anchor = GridBagConstraints.CENTER;
        gbc.gridx = 0;
        gbc.weightx = bobot[0];
        gbc.insets = new Insets(0, 0, 0, Tema.skala(sela[0]));
        pilihProduk.setFont(Tema.huruf(Font.PLAIN, 9.5f));
        pilihProduk.setPreferredSize(new Dimension(0, Tema.skala(34)));
        // Lebar minimum bawaan combo mengikuti teks terpanjang; nol-kan agar kolom dibagi
        // mengikuti bobot foto (combo lebar, Stok Fisik & Dampak sama lebar).
        pilihProduk.setMinimumSize(new Dimension(0, Tema.skala(34)));
        // JComboBox membatasi lebar maksimum pada lebar preferensinya; buka batas itu agar
        // combo benar-benar mengisi kolom pertamanya seperti foto.
        pilihProduk.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(34)));
        pilihProduk.addActionListener(e -> perbaruiSelisih());
        kartu.add(pilihProduk, gbc);

        gbc.gridx = 1;
        gbc.weightx = bobot[1];
        gbc.insets = new Insets(0, 0, 0, Tema.skala(sela[1]));
        stokFisik.setFont(Tema.huruf(Font.BOLD, 13f));
        stokFisik.setForeground(Tema.TEKS);
        stokFisik.setHorizontalAlignment(JTextField.RIGHT);
        stokFisik.putClientProperty("JTextField.placeholderText", "0");
        stokFisik.setPreferredSize(new Dimension(0, Tema.skala(34)));
        stokFisik.setMinimumSize(new Dimension(0, Tema.skala(34)));
        stokFisik.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Tema.AKSEN, 1, true),
                BorderFactory.createEmptyBorder(Tema.skala(4), Tema.skala(10),
                        Tema.skala(4), Tema.skala(10))));
        stokFisik.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                perbaruiSelisih();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                perbaruiSelisih();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                perbaruiSelisih();
            }
        });
        kartu.add(stokFisik, gbc);

        // Kotak dampak membentang dari baris judul sampai baris isian dan menempel bawah,
        // seperti foto acuan: lebih tinggi daripada isian namun tidak menghimpitnya.
        gbc.gridx = 2;
        gbc.gridy = 0;
        gbc.gridheight = 2;
        gbc.weightx = bobot[2];
        gbc.anchor = GridBagConstraints.SOUTH;
        gbc.insets = new Insets(0, 0, 0, 0);
        kotakSelisih.setLayout(new BoxLayout(kotakSelisih, BoxLayout.Y_AXIS));
        kotakSelisih.setBorder(BorderFactory.createEmptyBorder(Tema.skala(7), Tema.skala(12),
                Tema.skala(6), Tema.skala(12)));
        labelSelisih.setAlignmentX(LEFT_ALIGNMENT);
        labelKerugian.setAlignmentX(LEFT_ALIGNMENT);
        kotakSelisih.add(labelSelisih);
        kotakSelisih.add(Box.createVerticalStrut(Tema.skala(1)));
        kotakSelisih.add(labelKerugian);
        kotakSelisih.setPreferredSize(new Dimension(0, Tema.skala(46)));
        kotakSelisih.setMinimumSize(new Dimension(0, Tema.skala(46)));
        kartu.add(kotakSelisih, gbc);

        gbc.gridy = 2;
        gbc.gridx = 0;
        gbc.gridwidth = 3;
        gbc.gridheight = 1;
        gbc.weightx = 1;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(Tema.skala(13), 0, 0, 0);
        JLabel catatan = Ui.label("Selisih negatif otomatis tercatat sebagai kerugian susut/rusak "
                + "pada Laporan Laba/Rugi; surplus hanya dicatat di audit log.",
                false, 9.75f, Tema.TEKS_LEMBUT);
        kartu.add(catatan, gbc);

        kartu.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(116)));
        kartu.setPreferredSize(new Dimension(0, Tema.skala(116)));
        return kartu;
    }

    private JPanel buatAudit() {
        PanelBulat kartu = Ui.kartu(14);
        // Foto acuan: judul berjarak 10 px dari tepi, sedangkan kepala & garis baris tabel
        // menutup penuh lebar kartu (tanpa padding samping).
        kartu.setBorder(BorderFactory.createEmptyBorder(Tema.skala(12), 0, 0, 0));
        kartu.setLayout(new BorderLayout());
        JPanel kepala = Ui.transparan(new BorderLayout());
        kepala.add(Ui.label("Riwayat Audit Log (Append-Only)", true, 14.5f, Tema.TEKS),
                BorderLayout.WEST);
        kepala.add(Ui.label("Tidak dapat diubah atau dihapus", false, 9.5f, Tema.TEKS_REDUP),
                BorderLayout.EAST);
        kepala.setBorder(BorderFactory.createEmptyBorder(0, Tema.skala(19), Tema.skala(9),
                Tema.skala(10)));

        // Tiga baris tinggi (44 px) seperti foto acuan, bukan empat baris rapat 30 px.
        Ui.gayaTabel(tabelAudit, 44);
        tabelAudit.getTableHeader().setPreferredSize(new Dimension(0, Tema.skala(30)));
        tabelAudit.getTableHeader().setDefaultRenderer(new Ui.RendererHeader(
                SwingConstants.LEFT, 13, 8, 9.5f, Tema.PERMUKAAN_LEMBUT));
        tabelAudit.setDefaultRenderer(Object.class, new Ui.RendererBaris(13, 10));
        tabelAudit.getColumnModel().getColumn(0).setPreferredWidth(Tema.skala(201));
        tabelAudit.getColumnModel().getColumn(1).setPreferredWidth(Tema.skala(133));
        tabelAudit.getColumnModel().getColumn(2).setPreferredWidth(Tema.skala(212));
        tabelAudit.getColumnModel().getColumn(3).setPreferredWidth(Tema.skala(217));
        tabelAudit.getColumnModel().getColumn(4).setPreferredWidth(Tema.skala(505));
        tabelAudit.getColumnModel().getColumn(2).setCellRenderer(new RendererAksi());
        JScrollPane scroll = new JScrollPane(tabelAudit);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Tema.PERMUKAAN);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);

        kartu.add(kepala, BorderLayout.NORTH);
        kartu.add(scroll, BorderLayout.CENTER);
        kartu.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.skala(205)));
        kartu.setPreferredSize(new Dimension(0, Tema.skala(205)));
        return kartu;
    }

    @Override
    public void muatUlang() {
        if (sedangMemuat) {
            return;
        }
        sedangMemuat = true;
        new SwingWorker<Data, Void>() {
            @Override
            protected Data doInBackground() {
                List<Produk> p = konteks.master().cariProdukAktif(null, null, Integer.MAX_VALUE, 0);
                List<LaporanService.JejakAudit> audit = konteks.laporan().jejakAudit(3);
                return new Data(p, audit);
            }

            @Override
            protected void done() {
                sedangMemuat = false;
                try {
                    Data data = get();
                    produk = data.produk();
                    isiProduk();
                    modelAudit.setData(data.audit());
                    perbaruiSelisih();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    Toast.galat(PanelOpname.this, "Gagal memuat data: " + pesan(e.getCause()));
                }
            }
        }.execute();
    }

    private record Data(List<Produk> produk, List<LaporanService.JejakAudit> audit) {
    }

    private void isiProduk() {
        Object sebelumnya = pilihProduk.getSelectedItem();
        pilihProduk.removeAllItems();
        for (Produk p : produk) {
            pilihProduk.addItem(p.getNama() + " (Stok Sistem: " + p.getStokPcs()
                    + " pcs · HPP " + Ui.rupiah(p.getHppTerkini()) + ")");
        }
        if (sebelumnya != null) {
            pilihProduk.setSelectedItem(sebelumnya);
        }
    }

    private Produk produkTerpilih() {
        int indeks = pilihProduk.getSelectedIndex();
        return indeks < 0 || indeks >= produk.size() ? null : produk.get(indeks);
    }

    private void perbaruiSelisih() {
        Produk p = produkTerpilih();
        if (p == null) {
            labelSelisih.setText("Pilih produk terlebih dahulu");
            labelSelisih.setForeground(Tema.TEKS_REDUP);
            labelKerugian.setText("—");
            labelKerugian.setForeground(Tema.TEKS_REDUP);
            kotakSelisih.setIsi(Tema.ABU_LEMBUT);
            kotakSelisih.setGaris(Tema.GARIS);
            return;
        }
        Integer fisik = angka(stokFisik.getText());
        if (fisik == null) {
            labelSelisih.setText("Stok fisik belum diisi");
            labelSelisih.setForeground(Tema.TEKS_REDUP);
            labelKerugian.setText("Sistem " + p.getStokPcs() + " pcs");
            labelKerugian.setForeground(Tema.TEKS_REDUP);
            kotakSelisih.setIsi(Tema.ABU_LEMBUT);
            kotakSelisih.setGaris(Tema.GARIS);
            return;
        }
        int selisih = fisik - p.getStokPcs();
        if (selisih == 0) {
            labelSelisih.setText("Cocok · tidak ada selisih");
            labelSelisih.setForeground(Tema.SUKSES_TERANG);
            labelKerugian.setText("—");
            labelKerugian.setForeground(Tema.SUKSES_TERANG);
            kotakSelisih.setIsi(Tema.HIJAU_LEMBUT);
            kotakSelisih.setGaris(Tema.HIJAU_GARIS);
        } else if (selisih < 0) {
            long kerugian = (long) -selisih * p.getHppTerkini();
            labelSelisih.setText("Selisih " + selisih + " pcs · Kerugian Susut");
            labelSelisih.setForeground(Tema.BAHAYA);
            labelKerugian.setText(Ui.rupiah(kerugian));
            labelKerugian.setForeground(Tema.BAHAYA);
            kotakSelisih.setIsi(Tema.MERAH_LEMBUT);
            kotakSelisih.setGaris(Tema.MERAH_GARIS);
        } else {
            labelSelisih.setText("Selisih +" + selisih + " pcs · surplus");
            labelSelisih.setForeground(Tema.KUNING);
            labelKerugian.setText("Hanya dicatat di audit log");
            labelKerugian.setForeground(Tema.KUNING);
            kotakSelisih.setIsi(Tema.KUNING_LEMBUT);
            kotakSelisih.setGaris(Tema.KUNING_GARIS);
        }
        kotakSelisih.repaint();
    }

    private void simpan() {
        Produk p = produkTerpilih();
        if (p == null) {
            Toast.galat(this, "Pilih produk yang akan diopname.");
            return;
        }
        Integer fisik = angka(stokFisik.getText());
        if (fisik == null) {
            Toast.galat(this, "Stok fisik wajib diisi dengan angka bulat.");
            stokFisik.requestFocusInWindow();
            return;
        }
        if (fisik == p.getStokPcs()) {
            Toast.peringatan(this, "Stok fisik sama dengan stok sistem; tidak ada yang disesuaikan.");
            return;
        }
        int konfirmasi = JOptionPane.showConfirmDialog(this,
                "Setel stok '" + p.getNama() + "' dari " + p.getStokPcs() + " pcs menjadi "
                        + fisik + " pcs?\nTindakan ini tercatat permanen pada audit log.",
                "Simpan Stock Opname", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (konfirmasi != JOptionPane.YES_OPTION) {
            return;
        }
        tombolSimpan.setEnabled(false);
        tombolSimpan.setText("MENYIMPAN…");
        new SwingWorker<OpnameService.RingkasanOpname, Void>() {
            @Override
            protected OpnameService.RingkasanOpname doInBackground() {
                List<OpnameService.ItemOpname> item = new ArrayList<>();
                item.add(new OpnameService.ItemOpname(p.getId(), fisik));
                return konteks.opname().catat(pengguna.getId(), item);
            }

            @Override
            protected void done() {
                tombolSimpan.setText("Simpan Opname");
                tombolSimpan.setEnabled(true);
                try {
                    OpnameService.RingkasanOpname hasil = get();
                    OpnameService.HasilOpname h = hasil.baris().get(0);
                    Toast.sukses(PanelOpname.this, "Opname tersimpan · " + h.namaProduk() + ": sistem "
                            + h.stokSistem() + " ke fisik " + h.stokFisik() + " (selisih "
                            + h.selisih() + " pcs · kerugian " + Ui.rupiah(h.kerugianSen()) + ").");
                    stokFisik.setText("");
                    muatUlang();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    Toast.galat(PanelOpname.this, pesan(e.getCause()));
                }
            }
        }.execute();
    }

    private static Integer angka(String teks) {
        if (teks == null || teks.isBlank()) {
            return null;
        }
        try {
            int n = Integer.parseInt(teks.trim());
            return n < 0 ? null : n;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String nilaiJson(String json, String kunci) {
        if (json == null) {
            return null;
        }
        Matcher teks = Pattern.compile("\"" + Pattern.quote(kunci) + "\"\\s*:\\s*\"([^\"]*)\"")
                .matcher(json);
        if (teks.find()) {
            return teks.group(1);
        }
        Matcher angka = Pattern.compile("\"" + Pattern.quote(kunci) + "\"\\s*:\\s*(-?\\d+)")
                .matcher(json);
        return angka.find() ? angka.group(1) : null;
    }

    private static String tampilEntitas(LaporanService.JejakAudit j) {
        String entitas = j.entitas() == null ? "" : j.entitas();
        return switch (entitas) {
            case "produk" -> {
                String nama = nilaiJson(j.detail(), "nama");
                yield nama != null ? nama : "produk #" + j.entitasId();
            }
            case "penjualan" -> j.entitasId() == null ? "penjualan" : Ui.nomorTrx(j.entitasId());
            case "database" -> {
                String file = nilaiJson(j.detail(), "file");
                yield file == null ? "database" : file.substring(file.lastIndexOf('/') + 1);
            }
            case "users" -> {
                String nama = nilaiJson(j.detail(), "username");
                yield nama != null ? nama : "pengguna";
            }
            default -> entitas + (j.entitasId() == null ? "" : " #" + j.entitasId());
        };
    }

    private static String ringkasan(LaporanService.JejakAudit j) {
        String aksi = j.aksi() == null ? "" : j.aksi();
        switch (aksi) {
            case "VOID_PENJUALAN" -> {
                String alasan = nilaiJson(j.detail(), "alasan");
                String total = nilaiJson(j.detail(), "total");
                String nominal = total == null ? "" : " · " + Ui.rupiah(Long.parseLong(total));
                return (alasan == null ? "Void tanpa alasan" : alasan) + nominal;
            }
            case "STOCK_OPNAME" -> {
                String sistem = nilaiJson(j.detail(), "stok_sistem");
                String fisik = nilaiJson(j.detail(), "stok_fisik");
                String selisih = nilaiJson(j.detail(), "selisih_pcs");
                String rugi = nilaiJson(j.detail(), "nilai_kerugian_sen");
                StringBuilder sb = new StringBuilder();
                sb.append("Sistem ").append(sistem).append(" ke Fisik ").append(fisik);
                if (selisih != null) {
                    sb.append(" (selisih ").append(selisih).append(" pcs");
                    if (rugi != null && Long.parseLong(rugi) > 0) {
                        sb.append(" · rugi ").append(Ui.rupiah(Long.parseLong(rugi)));
                    }
                    sb.append(')');
                }
                return sb.toString();
            }
            case "BACKUP" -> {
                String file = nilaiJson(j.detail(), "file");
                return file == null ? "Backup database" : "Disimpan ke " + file;
            }
            case "LOGIN_GAGAL" -> {
                String alasan = nilaiJson(j.detail(), "alasan");
                return "Percobaan login gagal" + (alasan == null ? "" : " · " + alasan);
            }
            case "EDIT_MASTER" -> {
                String operasi = nilaiJson(j.detail(), "operasi");
                String nama = nilaiJson(j.detail(), "nama");
                return (nama == null ? "Master data" : nama)
                        + (operasi == null ? "" : " · " + operasi);
            }
            default -> {
                return j.detail() == null ? "—" : j.detail();
            }
        }
    }

    private static String pesan(Throwable t) {
        return t == null || t.getMessage() == null ? "kesalahan tidak diketahui" : t.getMessage();
    }

    private static final class ModelAudit extends AbstractTableModel {
        private final String[] kolom = {"Waktu", "Pengguna", "Aksi", "Entitas", "Ringkasan Detail"};
        private List<LaporanService.JejakAudit> data = List.of();

        void setData(List<LaporanService.JejakAudit> dataBaru) {
            data = dataBaru;
            fireTableDataChanged();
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
            LaporanService.JejakAudit j = data.get(baris);
            return switch (kolom) {
                case 0 -> j.waktu() != null && j.waktu().length() >= 16
                        ? j.waktu().substring(0, 16) : j.waktu();
                case 1 -> j.pengguna() == null ? "sistem" : j.pengguna();
                case 2 -> j.aksi();
                case 3 -> tampilEntitas(j);
                case 4 -> ringkasan(j);
                default -> "";
            };
        }

        @Override
        public boolean isCellEditable(int baris, int kolom) {
            return false;
        }
    }

    private static final class RendererAksi extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable tabel, Object nilai, boolean dipilih,
                                                       boolean fokus, int baris, int kolom) {
            String aksi = String.valueOf(nilai);
            Color isi;
            Color warna;
            Color garis;
            switch (aksi) {
                case "VOID_PENJUALAN" -> {
                    isi = Tema.MERAH_LEMBUT;
                    warna = Tema.BAHAYA;
                    garis = Tema.MERAH_GARIS;
                }
                case "STOCK_OPNAME" -> {
                    isi = Tema.KUNING_LEMBUT;
                    warna = Tema.KUNING;
                    garis = Tema.KUNING_GARIS;
                }
                case "BACKUP" -> {
                    isi = Tema.BIRU_LEMBUT;
                    warna = Tema.AKSEN;
                    garis = null;
                }
                case "EDIT_MASTER" -> {
                    isi = Tema.ABU_LEMBUT;
                    warna = Tema.TEKS_LEMBUT;
                    garis = Tema.GARIS;
                }
                default -> {
                    isi = Tema.MERAH_LEMBUT;
                    warna = Tema.BAHAYA;
                    garis = Tema.MERAH_GARIS;
                }
            }
            Chip chip = new Chip(aksi, null, isi, warna, garis, warna, 20, 8.5f, 8, 3);
            // GridBag memusatkan chip secara vertikal; BoxLayout X_AXIS memotong tingginya.
            JPanel deret = Ui.transparan(new java.awt.GridBagLayout());
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.gridx = 0;
            gbc.gridy = 0;
            gbc.weightx = 1;
            gbc.anchor = GridBagConstraints.WEST;
            deret.add(chip, gbc);
            JPanel panel = Ui.transparan(new BorderLayout());
            panel.add(deret, BorderLayout.CENTER);
            if (dipilih) {
                panel.setOpaque(true);
                panel.setBackground(Tema.BIRU_LEMBUT);
            }
            panel.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.GARIS_TABEL),
                    BorderFactory.createEmptyBorder(0, Tema.skala(13), 0, Tema.skala(8))));
            return panel;
        }
    }
}
