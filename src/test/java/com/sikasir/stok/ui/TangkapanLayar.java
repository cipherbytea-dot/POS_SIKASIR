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
        // Tanggal/jam foto acuan: pratinjau deterministik, produksi tidak pernah menyetel ini.
        if (opsi.get("tanggal") != null) {
            System.setProperty("sikasir.tanggal", opsi.get("tanggal"));
        }
        if (opsi.get("jam") != null) {
            System.setProperty("sikasir.jam", opsi.get("jam"));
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
        if (opsi.get("dialog") != null) {
            tangkapDialog(konteks, mode, opsi, keluaran);
            Runtime.getRuntime().halt(0);
        }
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
        if (opsi.get("tab") != null) {
            SwingUtilities.invokeAndWait(() -> {
                PanelLaporan laporan = cariKomponen(isi, PanelLaporan.class);
                if (laporan != null) {
                    laporan.bukaTab(opsi.get("tab"));
                }
            });
            Thread.sleep(500);
        }
        if (opsi.containsKey("pos-isi")) {
            int jumlah = Integer.parseInt(opsi.getOrDefault("pos-isi", "3"));
            SwingUtilities.invokeAndWait(() -> klikProduk(isi, jumlah));
            Thread.sleep(400);
        }
        if (opsi.get("pos-produk") != null) {
            SwingUtilities.invokeAndWait(() -> klikProdukBernama(isi, opsi.get("pos-produk")));
            Thread.sleep(400);
        }
        if (opsi.get("pos-bayar") != null) {
            SwingUtilities.invokeAndWait(() -> {
                PanelPOS panel = cariKomponen(isi, PanelPOS.class);
                if (panel != null) {
                    ketik(panel, "inputBayar", opsi.get("pos-bayar"));
                }
            });
            Thread.sleep(300);
        }
        if (opsi.containsKey("tutup-contoh")) {
            SwingUtilities.invokeAndWait(() -> isiTutupContoh(isi));
            Thread.sleep(300);
        }
        if (opsi.containsKey("opname-contoh")) {
            SwingUtilities.invokeAndWait(() -> isiOpnameContoh(isi, opsi.getOrDefault("opname-fisik", "45")));
            Thread.sleep(300);
        }
        if (opsi.containsKey("beli-contoh")) {
            SwingUtilities.invokeAndWait(() -> isiPembelianContoh(isi));
            Thread.sleep(300);
        }

        if (opsi.containsKey("debug-ukuran")) {
            SwingUtilities.invokeAndWait(() -> cetakUkuran(isi, 0));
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

    /**
     * Tangkap komponen dialog L11/L12 (struk, void, buka sesi, PIN, popover) tanpa
     * menampilkan jendela — hasilnya dipakai membandingkan dengan foto acuan.
     */
    private static void tangkapDialog(KonteksAplikasi konteks, String mode, Map<String, String> opsi,
                                      String keluaran) throws Exception {
        String jenis = opsi.get("dialog");
        UserBundle bundle = switch (mode) {
            case "owner" -> login(konteks, "owner", wajib(opsi, "username"), opsi.get("password"),
                    wajib(opsi, "pin").toCharArray());
            case "kasir" -> login(konteks, "kasir", wajib(opsi, "username"), null,
                    wajib(opsi, "pin").toCharArray());
            default -> throw new IllegalArgumentException("Dialog butuh mode kasir/owner.");
        };

        long idPenjualan = konteks.penjualan().nomorBerikutnya() - 1;
        if (opsi.containsKey("jual-struk")) {
            idPenjualan = jualStrukContoh(konteks, bundle.pengguna().getId());
        }

        AtomicReference<javax.swing.JDialog> ref = new AtomicReference<>();
        AtomicReference<BarisPopoverAksi> refPopover = new AtomicReference<>();
        long id = idPenjualan;
        com.sikasir.stok.model.Penjualan penjualan = id > 0
                ? konteks.penjualan().struk(id).penjualan() : null;
        switch (jenis) {
            case "struk" -> SwingUtilities.invokeAndWait(() -> ref.set(new DialogStruk(null, konteks,
                    bundle.pengguna(), id, () -> { })));
            case "void" -> SwingUtilities.invokeAndWait(() -> ref.set(new DialogVoidPIN(null, konteks,
                    bundle.pengguna(), penjualan)));
            case "buka-sesi" -> SwingUtilities.invokeAndWait(() -> ref.set(new DialogBukaSesi(null,
                    konteks, bundle.pengguna(), () -> { })));
            case "riwayat" -> SwingUtilities.invokeAndWait(() -> ref.set(new DialogRiwayatShift(
                    null, konteks, bundle.pengguna(), () -> { })));
            case "supplier" -> SwingUtilities.invokeAndWait(() -> ref.set(new DialogSupplier(null,
                    konteks, bundle.pengguna(), null, () -> { })));
            case "kategori" -> SwingUtilities.invokeAndWait(() -> ref.set(new DialogKategori(null,
                    konteks, bundle.pengguna(), null, 7, () -> { })));
            case "pin" -> {
                Long uang = Ui.parseRupiah(opsi.getOrDefault("uang", "1.288.000"));
                SwingUtilities.invokeAndWait(() -> ref.set(new DialogPINKonfirmasi(null, konteks,
                        bundle.pengguna(), uang == null ? 0 : uang, null, () -> { })));
            }
            case "popover" -> SwingUtilities.invokeAndWait(() -> refPopover.set(new BarisPopoverAksi()
                    .tambah("Lihat Detail Struk", Ikon.STRUK, null, () -> { })
                    .tambah("Cetak Ulang Struk", Ikon.PRINTER, null, () -> { })
                    .tambah("Void Transaksi (PIN Pemilik)", Ikon.HAPUS, Tema.BAHAYA, () -> { })));
            case "popover-produk" -> SwingUtilities.invokeAndWait(() -> refPopover.set(
                    new BarisPopoverAksi()
                            .tambah("Ubah Harga & Rasio Dus", Ikon.PENSIL, null, () -> { })
                            .tambah("Stock Opname Cepat", Ikon.PAPAN_CENTANG, null, () -> { })
                            .tambah("Perbarui Tanggal Kedaluwarsa", Ikon.KALENDER, null, () -> { })
                            .tambah("Nonaktifkan Produk (Arsip)", Ikon.HAPUS, Tema.BAHAYA, () -> { })));
            default -> throw new IllegalArgumentException("Jenis dialog tidak dikenal: " + jenis);
        }

        Thread.sleep(900);

        File berkas = new File(keluaran);
        if (berkas.getParentFile() != null) {
            berkas.getParentFile().mkdirs();
        }
        if (refPopover.get() != null) {
            JPanel konten = refPopover.get().konten();
            simpanKomponen(konten, berkas);
        } else {
            simpanKomponen(ref.get().getContentPane(), berkas);
        }
        System.out.println("Tangkapan dialog " + jenis + " → " + berkas);
    }

    /** Simpan komponen apa adanya setelah tata letak dipaksa selesai (tanpa Robot). */
    private static void simpanKomponen(java.awt.Component komponen, File berkas) throws Exception {
        AtomicReference<BufferedImage> gambar = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            java.awt.Dimension ukuran = komponen.getPreferredSize();
            komponen.setSize(ukuran.width, ukuran.height);
            paksaLetak(komponen);
            BufferedImage citra = new BufferedImage(Math.max(1, komponen.getWidth()),
                    Math.max(1, komponen.getHeight()), BufferedImage.TYPE_INT_RGB);
            Graphics2D g2 = citra.createGraphics();
            g2.setColor(Tema.LATAR_MASUK);
            g2.fillRect(0, 0, citra.getWidth(), citra.getHeight());
            komponen.printAll(g2);
            g2.dispose();
            gambar.set(citra);
        });
        ImageIO.write(gambar.get(), "png", berkas);
    }

    private static void paksaLetak(java.awt.Component komponen) {
        if (komponen instanceof java.awt.Container wadah) {
            wadah.doLayout();
            for (java.awt.Component anak : wadah.getComponents()) {
                paksaLetak(anak);
            }
        }
    }

    /** Jual contoh struk foto #TRX-0048: Aqua 2 + Indomie 3 + Teh Pucuk 1, tunai 50.000. */
    private static long jualStrukContoh(KonteksAplikasi konteks, long userId) {
        List<String> nama = List.of("Aqua Botol 600 ml", "Indomie Goreng Original",
                "Teh Pucuk Harum 350 ml");
        int[] qty = {2, 3, 1};
        List<com.sikasir.stok.model.Produk> produk =
                konteks.master().cariProdukAktif(null, null, Integer.MAX_VALUE, 0);
        List<com.sikasir.stok.service.PenjualanService.ItemKeranjang> item = new ArrayList<>();
        for (int i = 0; i < nama.size(); i++) {
            final int idx = i;
            com.sikasir.stok.model.Produk p = produk.stream()
                    .filter(x -> x.getNama().equals(nama.get(idx))).findFirst()
                    .orElseThrow(() -> new IllegalStateException(
                            "Produk demo tidak ditemukan: " + nama.get(idx)));
            item.add(new com.sikasir.stok.service.PenjualanService.ItemKeranjang(p.getId(), qty[idx]));
        }
        return konteks.penjualan().jual(new com.sikasir.stok.service.PenjualanService.PermintaanPenjualan(
                userId, item, 5_000_000L)).penjualanId();
    }

    private static void cetakUkuran(java.awt.Component komponen, int kedalaman) {
        if (kedalaman > 16) {
            return;
        }
        String nama = komponen.getClass().getSimpleName();
        if (komponen instanceof javax.swing.AbstractButton b && b.getText() != null) {
            nama += "[" + b.getText() + "]";
        }
        java.awt.Dimension p = komponen.getPreferredSize();
        java.awt.Dimension a = komponen.getSize();
        if (p.height > 60 || kedalaman < 4 || komponen instanceof com.sikasir.stok.ui.TombolBulat || komponen instanceof javax.swing.JScrollPane || komponen instanceof javax.swing.JViewport || (komponen instanceof javax.swing.JLabel jl && "Rp 8.000".equals(jl.getText()))) {
            System.out.println("  ".repeat(kedalaman) + nama + " pref=" + p.width + "x" + p.height
                    + " now=" + a.width + "x" + a.height + " alignX=" + komponen.getAlignmentX()
                    + " max=" + komponen.getMaximumSize().width
                    + " xy=" + komponen.getX() + "," + komponen.getY()
                    + " parent=" + (komponen.getParent() == null ? "-" : komponen.getParent().getClass().getSimpleName() + ":" + komponen.getParent().getWidth()));
        }
        if (komponen instanceof java.awt.Container wadah) {
            for (java.awt.Component anak : wadah.getComponents()) {
                cetakUkuran(anak, kedalaman + 1);
            }
        }
    }

    /** Klik beberapa kartu produk pertama untuk memeriksa tampilan Keranjang pada tangkapan. */
    private static void klikProduk(java.awt.Component akar, int jumlah) {
        List<TileProdukButton> kartu = new ArrayList<>();
        kumpulkanKartu(akar, kartu);
        for (int i = 0; i < Math.min(jumlah, kartu.size()); i++) {
            kartu.get(i).doClick();
        }
    }

    /** Klik kartu produk tertentu sesuai spesifikasi "Nama:qty,Nama:qty" (harness foto). */
    private static void klikProdukBernama(java.awt.Component akar, String spesifikasi) {
        List<TileProdukButton> kartu = new ArrayList<>();
        kumpulkanKartu(akar, kartu);
        for (String bagian : spesifikasi.split(",")) {
            int pisah = bagian.lastIndexOf(':');
            String nama = (pisah < 0 ? bagian : bagian.substring(0, pisah)).trim();
            int qty = pisah < 0 ? 1 : Integer.parseInt(bagian.substring(pisah + 1).trim());
            for (TileProdukButton tile : kartu) {
                if (tile.getProduk() != null && tile.getProduk().getNama().equalsIgnoreCase(nama)) {
                    for (int i = 0; i < qty; i++) {
                        tile.doClick();
                    }
                    break;
                }
            }
        }
    }

    private static <T> T cariKomponen(java.awt.Component komponen, Class<T> tipe) {
        if (tipe.isInstance(komponen)) {
            return tipe.cast(komponen);
        }
        if (komponen instanceof java.awt.Container wadah) {
            for (java.awt.Component anak : wadah.getComponents()) {
                T hasil = cariKomponen(anak, tipe);
                if (hasil != null) {
                    return hasil;
                }
            }
        }
        return null;
    }

    private static Object ambil(Object pemilik, String namaField) {
        try {
            java.lang.reflect.Field f = pemilik.getClass().getDeclaredField(namaField);
            f.setAccessible(true);
            return f.get(pemilik);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Gagal membaca field harness: " + namaField, e);
        }
    }

    private static void isi(Object pemilik, String namaField, Object nilai) {
        try {
            java.lang.reflect.Field f = pemilik.getClass().getDeclaredField(namaField);
            f.setAccessible(true);
            f.set(pemilik, nilai);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Gagal mengisi field harness: " + namaField, e);
        }
    }

    private static void ketik(Object pemilik, String namaField, String teks) {
        ((javax.swing.text.JTextComponent) ambil(pemilik, namaField)).setText(teks);
    }

    /** Isi contoh foto L07: uang fisik Rp 1.288.000 + catatan selisih. */
    private static void isiTutupContoh(java.awt.Component akar) {
        PanelTutupKasir panel = cariKomponen(akar, PanelTutupKasir.class);
        if (panel == null) {
            return;
        }
        ketik(panel, "inputFisik", Ui.angkaRupiah(128_800_000L));
        ketik(panel, "catatan", "Uang receh kembalian kurang Rp 12.000, perlu verifikasi struk #TRX-0041");
    }

    /** Isi contoh foto L06: Aqua 48 pcs, stok fisik 45 → selisih −3 / rugi Rp 7.458. */
    private static void isiOpnameContoh(java.awt.Component akar, String fisik) {
        PanelOpname panel = cariKomponen(akar, PanelOpname.class);
        if (panel == null) {
            return;
        }
        javax.swing.JComboBox<?> combo = (javax.swing.JComboBox<?>) ambil(panel, "pilihProduk");
        combo.setSelectedIndex(0);
        ketik(panel, "stokFisik", fisik);
    }

    /** Isi contoh foto L05: nota INV-2026-0452 dengan 3 baris dus seperti foto acuan. */
    private static void isiPembelianContoh(java.awt.Component akar) {
        PanelPembelian panel = cariKomponen(akar, PanelPembelian.class);
        if (panel == null) {
            return;
        }
        javax.swing.JComboBox<?> supplier = (javax.swing.JComboBox<?>) ambil(panel, "pilihSupplier");
        supplier.setSelectedItem("PT Sumber Snack Nusantara");
        ketik(panel, "nomorNota", "INV-2026-0452");
        ketik(panel, "tanggal", "02/12/2026");
        @SuppressWarnings("unchecked")
        List<Object> baris = (List<Object>) ambil(panel, "baris");
        @SuppressWarnings("unchecked")
        List<com.sikasir.stok.model.Produk> produk =
                (List<com.sikasir.stok.model.Produk>) ambil(panel, "produk");
        baris.clear();
        baris.add(barisPembelian(produk, "Aqua Botol 600 ml", "3", 6_000_000L));
        baris.add(barisPembelian(produk, "Chitato Sapi Panggang 68g", "2", 10_680_000L));
        baris.add(barisPembelian(produk, "Ultra Milk Cokelat 250 ml", "2", 12_480_000L));
        try {
            java.lang.reflect.Method render = PanelPembelian.class.getDeclaredMethod("renderBaris");
            render.setAccessible(true);
            render.invoke(panel);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Gagal merender baris pembelian", e);
        }
    }

    private static Object barisPembelian(List<com.sikasir.stok.model.Produk> daftar, String nama,
                                         String qty, long hargaSen) {
        com.sikasir.stok.model.Produk produk = daftar.stream()
                .filter(p -> p.getNama().equals(nama)).findFirst()
                .orElseThrow(() -> new IllegalStateException("Produk demo tidak ditemukan: " + nama));
        try {
            Class<?> kelas = Class.forName("com.sikasir.stok.ui.PanelPembelian$Baris");
            java.lang.reflect.Constructor<?> ctor =
                    kelas.getDeclaredConstructor(com.sikasir.stok.model.Produk.class);
            ctor.setAccessible(true);
            Object obj = ctor.newInstance(produk);
            isi(obj, "qty", qty);
            isi(obj, "harga", Ui.angkaRupiah(hargaSen));
            isi(obj, "satuan", "DUS");
            return obj;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Gagal membuat baris pembelian harness", e);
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
