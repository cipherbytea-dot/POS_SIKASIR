package com.sikasir.stok.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.JPanel;

import com.sikasir.stok.KonteksAplikasi;
import com.sikasir.stok.model.SesiKasir;
import com.sikasir.stok.model.User;

/**
 * Kerangka aplikasi setelah login: bar atas, sidebar per peran, dan area layar (CardLayout).
 *
 * <p>Layar kasir dibangun pada F4.2; layar pemilik menyusul pada F4.3. Tutup Kasir tampil
 * pada kartu penuh tanpa sidebar agar sama dengan foto acuan.
 */
public class PanelShell extends JPanel {

    private final CardLayout akarKartu = new CardLayout();
    private final JPanel akar = new JPanel(akarKartu);
    private final CardLayout kartu = new CardLayout();
    private final JPanel isi = new JPanel(kartu);
    private final Map<String, Layar> daftarLayar = new LinkedHashMap<>();
    private final BarAtas barAtas;
    private final BarSamping samping;
    private final PanelTutupKasir tutupKasir;
    private final String layarAwal;

    public PanelShell(KonteksAplikasi konteks, User pengguna, SesiKasir sesi, Runnable aksiKeluar) {
        setLayout(new BorderLayout());
        setBackground(Tema.LATAR);

        barAtas = new BarAtas(pengguna, sesi, aksiKeluar);
        samping = new BarSamping(pengguna, this::tampilkan);

        boolean pemilik = "PEMILIK".equals(pengguna.getRole());
        layarAwal = "Dashboard";

        JPanel beranda = new JPanel(new BorderLayout());
        beranda.setOpaque(true);
        beranda.setBackground(Tema.LATAR);
        beranda.add(barAtas, BorderLayout.NORTH);

        isi.setOpaque(true);
        isi.setBackground(Tema.LATAR);
        if (pemilik) {
            PanelDashboardPemilik dashboard = new PanelDashboardPemilik(konteks, pengguna);
            PanelLaporan laporan = new PanelLaporan(konteks, pengguna);
            PanelPengaturan pengaturan = new PanelPengaturan(konteks, pengguna);

            daftarLayar.put("Dashboard", dashboard);
            daftarLayar.put("Laporan", laporan);
            daftarLayar.put("Pengaturan", pengaturan);

            isi.add(dashboard, "Dashboard");
            isi.add(laporan, "Laporan");
            isi.add(pengaturan, "Pengaturan");
        } else {
            PanelDashboard dashboard = new PanelDashboard(konteks, pengguna, this::tampilkan);
            PanelPOS pos = new PanelPOS(konteks, pengguna);
            PanelInventaris inventaris = new PanelInventaris(konteks, pengguna, this::tampilkan);
            PanelSupplier supplier = new PanelSupplier(konteks, pengguna, this::tampilkan);
            PanelKategori kategori = new PanelKategori(konteks, pengguna, this::tampilkan);
            PanelPembelian pembelian = new PanelPembelian(konteks, pengguna);
            PanelOpname opname = new PanelOpname(konteks, pengguna);

            daftarLayar.put("Dashboard", dashboard);
            daftarLayar.put("POS Kasir", pos);
            daftarLayar.put("Master Data", inventaris);
            daftarLayar.put("Supplier", supplier);
            daftarLayar.put("Kategori", kategori);
            daftarLayar.put("Pembelian", pembelian);
            daftarLayar.put("Stock Opname", opname);

            isi.add(dashboard, "Dashboard");
            isi.add(pos, "POS Kasir");
            isi.add(inventaris, "Master Data");
            isi.add(supplier, "Supplier");
            isi.add(kategori, "Kategori");
            isi.add(pembelian, "Pembelian");
            isi.add(opname, "Stock Opname");
        }

        JPanel tengah = new JPanel(new BorderLayout());
        tengah.setOpaque(false);
        tengah.add(samping, BorderLayout.WEST);
        tengah.add(isi, BorderLayout.CENTER);
        beranda.add(tengah, BorderLayout.CENTER);

        tutupKasir = new PanelTutupKasir(konteks, pengguna, () -> tampilkan("Dashboard"));

        akar.setOpaque(true);
        akar.setBackground(Tema.LATAR);
        akar.add(beranda, "beranda");
        akar.add(tutupKasir, "penuh");
        add(akar, BorderLayout.CENTER);
        tampilkan(layarAwal);
    }

    private JPanel bungkusPlaceholder(String nama, String pesan) {
        JPanel bungkus = new JPanel(new BorderLayout());
        bungkus.setOpaque(false);
        bungkus.setBorder(BorderFactory.createEmptyBorder(Tema.skala(20), Tema.skala(20),
                Tema.skala(20), Tema.skala(20)));
        bungkus.add(new PanelPlaceholder(nama, pesan), BorderLayout.CENTER);
        return bungkus;
    }

    /** Pindah layar dari luar (dipakai harness tangkapan layar F4.2). */
    public void tampilkanLayar(String nama) {
        tampilkan(nama);
    }

    /**
     * Pindah layar. Tutup Kasir memakai kartu penuh tanpa sidebar; layar lain kembali ke
     * kerangka normal dan menyegarkan data dari DB.
     */
    private void tampilkan(String nama) {
        if ("Tutup Kasir".equals(nama)) {
            tutupKasir.muatUlang();
            akarKartu.show(akar, "penuh");
            return;
        }
        Layar layar = daftarLayar.get(nama);
        if (layar != null) {
            layar.muatUlang();
        }
        barAtas.setModePos("POS Kasir".equals(nama));
        kartu.show(isi, nama);
        // Supplier & Kategori adalah sub-layar Master Data: sorotan sidebar tetap di induknya.
        samping.setMenuAktif(switch (nama) {
            case "Supplier", "Kategori" -> "Master Data";
            default -> nama;
        });
        akarKartu.show(akar, "beranda");
    }

    /** Hentikan jam berjalan saat pengguna keluar. */
    public void hentikan() {
        barAtas.hentikan();
    }
}
