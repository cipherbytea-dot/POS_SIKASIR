package com.sikasir.stok.ui;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import javax.imageio.ImageIO;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import com.sikasir.stok.KonteksAplikasi;
import com.sikasir.stok.db.Skema;
import com.sikasir.stok.model.SesiKasir;
import com.sikasir.stok.service.AuthService;
import com.sikasir.stok.service.SeederService;

/**
 * Harness tangkapan layar untuk membandingkan hasil UI dengan foto {@code ui-referensi/}.
 *
 * <p>Bukan bagian aplikasi produksi: berkas ini hanya ada di {@code src/test} dan tidak
 * ikut ter-package ke fat-jar. Kredensial TIDAK pernah ditulis di kode — selalu lewat argumen.
 *
 * <p>Pemakaian:
 * <pre>
 * mvn -q test-compile exec:java -Dexec.classpathScope=test \
 *   -Dexec.mainClass=com.sikasir.stok.ui.TangkapanLayar \
 *   -Dexec.args="--mode=login --out=/tmp/login.png"
 *
 * -Dexec.args="--mode=kasir --username=... --pin=... --demo --out=/tmp/kasir.png"
 * -Dexec.args="--mode=owner --username=... --password=... --pin=... --out=/tmp/owner.png"
 * </pre>
 */
public final class TangkapanLayar {

    private TangkapanLayar() {
        // kelas utilitas
    }

    public static void main(String[] args) throws Exception {
        Map<String, String> opsi = new HashMap<>();
        for (String arg : args) {
            if (arg.startsWith("--")) {
                String isi = arg.substring(2);
                int samaDengan = isi.indexOf('=');
                if (samaDengan < 0) {
                    opsi.put(isi, "true");
                } else {
                    opsi.put(isi.substring(0, samaDengan), isi.substring(samaDengan + 1));
                }
            }
        }

        String mode = opsi.getOrDefault("mode", "login");
        int lebar = Integer.parseInt(opsi.getOrDefault("lebar", "1506"));
        int tinggi = Integer.parseInt(opsi.getOrDefault("tinggi", "808"));
        String keluaran = opsi.getOrDefault("out", "/tmp/opencode/tangkapan-" + mode + ".png");

        // Samakan skala UI dengan lebar kanvas yang diminta agar hasil tangkapan pada 1506 px
        // benar-benar 1:1 dengan foto acuan (bukan ikut lebar layar fisik).
        if (System.getProperty("sikasir.skala") == null) {
            System.setProperty("sikasir.skala", Double.toString(lebar / 1506.0));
        }

        Skema.inisialisasi();
        Tema.pasang();

        if (opsi.containsKey("demo")) {
            try {
                SeederService.HasilSeed hasil = new SeederService().muatDataDemo();
                System.out.println("Data demo dimuat: " + hasil);
            } catch (RuntimeException e) {
                System.out.println("Seeder demo dilewati: " + e.getMessage());
            }
        }

        KonteksAplikasi konteks = new KonteksAplikasi();
        JPanel isi;
        switch (mode) {
            case "login" -> {
                PanelMasuk masuk = new PanelMasuk(konteks, pengguna -> { },
                        opsi.getOrDefault("username", ""));
                // Pratinjau foto acuan menampilkan isian terisi; nilai tetap datang dari argumen.
                isiKolom(masuk, "pinKasir", opsi.get("pin"));
                isi = masuk;
            }
            case "login-pemilik" -> {
                PanelMasuk masuk = new PanelMasuk(konteks, pengguna -> { },
                        opsi.getOrDefault("username", ""));
                masuk.pilihPeran(true);
                isiKolom(masuk, "sandiPemilik", opsi.get("password"));
                isiKolom(masuk, "pinPemilik", opsi.get("pin"));
                isi = masuk;
            }
            case "kasir", "owner" -> {
                String username = wajib(opsi, "username");
                char[] pin = wajib(opsi, "pin").toCharArray();
                UserBundle bundle = login(konteks, mode, username, opsi.get("password"), pin);
                SesiKasir sesi = konteks.sesi().sesiAktif();
                PanelShell shell = new PanelShell(konteks, bundle.pengguna(), sesi, () -> { });
                if (opsi.get("layar") != null) {
                    shell.tampilkanLayar(opsi.get("layar"));
                }
                isi = shell;
            }
            default -> throw new IllegalArgumentException("Mode tidak dikenal: " + mode);
        }

        AtomicReference<JFrame> jendela = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            JFrame f = new JFrame("tangkapan");
            f.setUndecorated(true);
            f.setContentPane(isi);
            f.setSize(lebar, tinggi);
            f.setLocation(0, 0);
            f.setVisible(true);
            jendela.set(f);
        });

        // Beri waktu pewarnaan, deteksi printer, dan timer jam selesai sebelum ditangkap.
        Thread.sleep(1200);
        if (opsi.containsKey("pos-isi")) {
            int jumlah = Integer.parseInt(opsi.getOrDefault("pos-isi", "3"));
            SwingUtilities.invokeAndWait(() -> klikProduk(isi, jumlah));
            Thread.sleep(400);
        }

        JFrame f = jendela.get();
        Rectangle batas = f.getBounds();
        BufferedImage gambar = new BufferedImage(batas.width, batas.height,
                BufferedImage.TYPE_INT_RGB);
        // Robot.createScreenCapture hang di lingkungan Wayland/XWayland ini, jadi isi jendela
        // dilukis langsung ke buffer — hasil pikselnya identik dengan yang tampil di layar.
        SwingUtilities.invokeAndWait(() -> {
            Graphics2D g2 = gambar.createGraphics();
            g2.setColor(Tema.LATAR_MASUK);
            g2.fillRect(0, 0, gambar.getWidth(), gambar.getHeight());
            f.getContentPane().printAll(g2);
            g2.dispose();
        });
        File berkas = new File(keluaran);
        if (berkas.getParentFile() != null) {
            berkas.getParentFile().mkdirs();
        }
        ImageIO.write(gambar, "png", berkas);
        System.out.println("Tangkapan " + mode + " " + lebar + "x" + tinggi + " → " + berkas);
        // halt: exec plugin menunggu thread non-daemon EDT; harness uji tidak perlu shutdown hooks.
        Runtime.getRuntime().halt(0);
    }

    private record UserBundle(com.sikasir.stok.model.User pengguna) {
    }

    /** Klik beberapa kartu produk pertama untuk memeriksa tampilan Keranjang pada tangkapan. */
    private static void klikProduk(java.awt.Component akar, int jumlah) {
        List<TileProdukButton> kartu = new ArrayList<>();
        kumpulkanKartu(akar, kartu);
        for (int i = 0; i < Math.min(jumlah, kartu.size()); i++) {
            kartu.get(i).doClick();
        }
    }

    private static void kumpulkanKartu(java.awt.Component komponen, List<TileProdukButton> hasil) {
        if (komponen instanceof TileProdukButton tile) {
            hasil.add(tile);
        }
        if (komponen instanceof java.awt.Container wadah) {
            for (java.awt.Component anak : wadah.getComponents()) {
                kumpulkanKartu(anak, hasil);
            }
        }
    }

    private static UserBundle login(KonteksAplikasi konteks, String mode, String username,
                                    String sandi, char[] pin) {
        AuthService.HasilLogin hasil;
        if ("owner".equals(mode)) {
            if (sandi == null) {
                throw new IllegalArgumentException("Mode owner butuh --password=...");
            }
            hasil = konteks.auth().masukPemilik(username, sandi.toCharArray(), pin);
        } else {
            hasil = konteks.auth().masukKasir(username, pin);
        }
        if (!hasil.berhasil()) {
            throw new IllegalStateException("Login gagal: " + hasil.pesan());
        }
        return new UserBundle(hasil.pengguna());
    }

    private static String wajib(Map<String, String> opsi, String kunci) {
        String nilai = opsi.get(kunci);
        if (nilai == null || nilai.isBlank()) {
            throw new IllegalArgumentException("Argumen --" + kunci + "=... wajib untuk mode ini.");
        }
        return nilai;
    }

    /** Isi kolom pratinjau lewat refleksi; hanya harness uji, tidak dipakai kode produksi. */
    private static void isiKolom(PanelMasuk panel, String namaField, String nilai) {
        if (nilai == null) {
            return;
        }
        try {
            java.lang.reflect.Field field = PanelMasuk.class.getDeclaredField(namaField);
            field.setAccessible(true);
            KolomTeks kolom = (KolomTeks) field.get(panel);
            kolom.isiTeks(nilai);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Gagal mengisi kolom pratinjau: " + namaField, e);
        }
    }
}
