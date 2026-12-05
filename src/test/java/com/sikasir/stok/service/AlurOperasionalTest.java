package com.sikasir.stok.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import com.sikasir.stok.dao.AuditLogDao;
import com.sikasir.stok.dao.KategoriDao;
import com.sikasir.stok.dao.PenjualanDao;
import com.sikasir.stok.dao.ProdukDao;
import com.sikasir.stok.dao.SupplierDao;
import com.sikasir.stok.dao.UserDao;
import com.sikasir.stok.db.Koneksi;
import com.sikasir.stok.db.Skema;
import com.sikasir.stok.model.Kategori;
import com.sikasir.stok.model.Produk;
import com.sikasir.stok.model.Supplier;
import com.sikasir.stok.service.AuthService;
import com.sikasir.stok.service.LaporanService;
import com.sikasir.stok.service.MasterService;
import com.sikasir.stok.service.OpnameService;
import com.sikasir.stok.service.PembelianService;
import com.sikasir.stok.service.PenjualanService;
import com.sikasir.stok.service.SesiService;
import com.sikasir.stok.service.ServiceException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Uji end-to-end headless: satu hari operasional penuh lewat service asli,
 * sesuai PLAN F3.2 — buka sesi → beli → jual → void → opname → tutup → laporan.
 *
 * <p>Seluruh angka dihitung manual di komentar agar mudah diaudit.
 */
class AlurOperasionalTest {

    private static final long FULAN = 1;  // PEMILIK (seed)
    private static final long SYAMSU = 2; // KASIR (seed)

    @TempDir
    Path tempDir;

    private String url;
    private Connection conn;               // koneksi pemantau untuk asersi
    private ProdukDao produkDao;
    private PenjualanDao penjualanDao;
    private AuditLogDao auditLogDao;

    private MasterService master;
    private PembelianService pembelian;
    private PenjualanService penjualan;
    private SesiService sesi;
    private OpnameService opname;
    private LaporanService laporan;

    @BeforeEach
    void siapkan() throws SQLException {
        url = "jdbc:sqlite:" + tempDir.resolve("e2e.db");
        try (Connection bootstrap = Koneksi.buka(url)) {
            Skema.inisialisasi(bootstrap);
        }
        conn = Koneksi.buka(url);

        produkDao = new ProdukDao(conn);
        penjualanDao = new PenjualanDao(conn);
        auditLogDao = new AuditLogDao(conn);

        AuthService auth = new AuthService(new UserDao(conn), auditLogDao);
        master = new MasterService(produkDao, new SupplierDao(conn), new KategoriDao(conn),
                new UserDao(conn), auditLogDao, auth);
        pembelian = new PembelianService(() -> Koneksi.buka(url));
        penjualan = new PenjualanService(() -> Koneksi.buka(url));
        sesi = new SesiService(() -> Koneksi.buka(url));
        opname = new OpnameService(() -> Koneksi.buka(url));
        laporan = new LaporanService(() -> Koneksi.buka(url));
    }

    @AfterEach
    void bersihkan() throws SQLException {
        conn.close();
    }

    @Test
    @DisplayName("Satu hari operasional: buka → beli → jual → void → opname → tutup → laporan")
    void satuHariPenuh() {
        // ---------- 1) Login kasir ----------
        AuthService auth = new AuthService(new UserDao(conn), auditLogDao);
        assertTrue(auth.masukKasir("syamsu", "123456".toCharArray()).berhasil(), "login kasir gagal");

        // ---------- 2) Master: kategori, supplier, 2 produk ----------
        long katMinuman = master.tambahKategori(SYAMSU, kategori("Minuman", "#1B61C9")).getId();
        Supplier sup = new Supplier();
        sup.setNama("PT Grosir Uji");
        sup.setKontakTelepon("0812-0000-0000");
        long supplierId = master.tambahSupplier(SYAMSU, sup).getId();

        Produk kopi = new Produk();
        kopi.setNama("Kopi Test 165g");
        kopi.setKategoriId(katMinuman);
        kopi.setHargaJual(1_650_000);          // Rp 16.500
        kopi.setRasioKonversi(20);
        kopi.setStokMinimum(2);
        kopi.setTanggalExpired(LocalDate.now().plusDays(5).toString()); // menguji laporan kedaluwarsa
        long kopiId = master.tambahProduk(SYAMSU, kopi).getId();

        Produk aqua = new Produk();
        aqua.setNama("Aqua Test 600 ml");
        aqua.setKategoriId(katMinuman);
        aqua.setHargaJual(400_000);            // Rp 4.000
        aqua.setStokMinimum(10);
        long aquaId = master.tambahProduk(SYAMSU, aqua).getId();

        // ---------- 3) Buka sesi (modal Rp 300.000 = 30.000.000 sen) ----------
        var sesiAwal = sesi.bukaSesi(SYAMSU, 30_000_000L);
        assertEquals("AKTIF", sesiAwal.getStatus());

        // ---------- 4) Pembelian: Kopi 1 DUS (20 pcs) + Aqua 40 pcs ----------
        PembelianService.HasilNota nota = pembelian.catat(new PembelianService.PermintaanNota(
                supplierId, SYAMSU, null, "INV-E2E-001", null, null, List.of(
                        new PembelianService.BarisNota(kopiId, "DUS", 1, 26_400_000, 0),   // 1.320.000/pcs
                        new PembelianService.BarisNota(aquaId, "PCS", 40, 250_000, 0))));   // 250.000/pcs
        assertEquals(26_400_000 + 40 * 250_000L, nota.totalBayar());
        assertEquals(20, produkDao.cariId(kopiId).orElseThrow().getStokPcs());
        assertEquals(1_320_000, produkDao.cariId(kopiId).orElseThrow().getHppTerkini());
        assertEquals(40, produkDao.cariId(aquaId).orElseThrow().getStokPcs());

        // ---------- 5) Penjualan ----------
        // Transaksi 1: Kopi 2 + Aqua 3 = 3.300.000 + 1.200.000 = 4.500.000; bayar 10.000.000 → kembali 5.500.000
        PenjualanService.HasilPenjualan t1 = penjualan.jual(new PenjualanService.PermintaanPenjualan(SYAMSU,
                List.of(new PenjualanService.ItemKeranjang(kopiId, 2), new PenjualanService.ItemKeranjang(aquaId, 3)),
                10_000_000));
        assertEquals(4_500_000, t1.total());
        assertEquals(5_500_000, t1.kembalian());

        // Transaksi 2: Aqua 2 = 800.000; bayar 1.000.000 → kembali 200.000 (akan di-VOID)
        PenjualanService.HasilPenjualan t2 = penjualan.jual(new PenjualanService.PermintaanPenjualan(SYAMSU,
                List.of(new PenjualanService.ItemKeranjang(aquaId, 2)), 1_000_000));
        assertEquals(800_000, t2.total());
        assertEquals(200_000, t2.kembalian());

        // Anti-minus: coba jual Aqua lebih dari stok
        assertThrows(ServiceException.class, () -> penjualan.jual(new PenjualanService.PermintaanPenjualan(
                SYAMSU, List.of(new PenjualanService.ItemKeranjang(aquaId, 999)), 999_000_000)));
        assertEquals(35, produkDao.cariId(aquaId).orElseThrow().getStokPcs(),
                "stok Aqua setelah 2 transaksi: 40-3-2 = 35");

        // ---------- 6) Void transaksi 2 oleh PEMILIK ----------
        sesi.voidPenjualan(t2.penjualanId(), FULAN, "654321".toCharArray(), "Salah input jumlah");
        assertEquals("VOID", penjualanDao.cariId(t2.penjualanId()).orElseThrow().getStatus());
        assertEquals(37, produkDao.cariId(aquaId).orElseThrow().getStokPcs(), "stok Aqua kembali +2");

        // ---------- 7) Opname: fisik Aqua 35 (sistem 37) → kurang 2 → kerugian 2×250.000 ----------
        var op = opname.catat(SYAMSU, List.of(new OpnameService.ItemOpname(aquaId, 35)));
        assertEquals(500_000, op.totalKerugian());

        // Pengeluaran laci Rp 10.000
        sesi.catatPengeluaran(1_000_000, "Beli plastik");

        // ---------- 8) Tutup sesi (PIN Kasir) ----------
        // tunai LUNAS = 4.500.000 (transaksi 2 VOID dikecualikan)
        // saldo = 30.000.000 + 4.500.000 − 1.000.000 = 33.500.000
        // fisik 33.490.000 → selisih −10.000 → wajib catatan
        assertThrows(ServiceException.class,
                () -> sesi.tutupSesi(SYAMSU, "123456".toCharArray(), 33_490_000, null));
        SesiService.RingkasanRekonsiliasi tutup =
                sesi.tutupSesi(SYAMSU, "123456".toCharArray(), 33_490_000, "Selisih kas Rp 100");
        assertEquals(33_500_000, tutup.saldoSeharusnya());
        assertEquals(-10_000, tutup.selisih());

        // Sesi beku: jual lagi & tutup lagi harus ditolak
        assertThrows(ServiceException.class, () -> penjualan.jual(new PenjualanService.PermintaanPenjualan(
                SYAMSU, List.of(new PenjualanService.ItemKeranjang(aquaId, 1)), 1_000_000)));
        assertThrows(ServiceException.class,
                () -> sesi.tutupSesi(SYAMSU, "123456".toCharArray(), 0, null));

        // ---------- 9) Laporan ----------
        LocalDate hariIni = LocalDate.now();
        LaporanService.RingkasanLabaRugi laba = laporan.labaRugi(hariIni, hariIni);
        // omzet hanya transaksi LUNAS (t1): 4.500.000
        assertEquals(4_500_000, laba.omzet());
        // hpp: Kopi 2×1.320.000 + Aqua 3×250.000 = 3.390.000
        assertEquals(3_390_000, laba.hpp());
        assertEquals(1_110_000, laba.labaKotor());
        assertEquals(500_000, laba.kerugianSusut());
        assertEquals(610_000, laba.labaSetelahSusut());
        assertEquals(1, laba.jumlahTransaksi());

        LaporanService.RekapPembelian rekap = laporan.rekapPembelian(hariIni, hariIni);
        assertEquals(1, rekap.jumlahNota());
        assertEquals(2, rekap.nota().get(0).jumlahItem());
        assertEquals(60, rekap.totalPcs());
        assertEquals(nota.totalBayar(), rekap.totalPembelian());

        LaporanService.LabaKategori kategori = laporan.labaPerKategori(hariIni, hariIni).get(0);
        assertEquals("Minuman", kategori.kategori());

        // Kedaluwarsa: Kopi ber-ekspirasi 5 hari ke depan harus muncul di batas 14 hari
        assertTrue(laporan.stokKedaluwarsa(14).stream().anyMatch(k -> k.nama().equals("Kopi Test 165g")));

        List<LaporanService.RingkasanSesi> riwayat = laporan.riwayatRekonsiliasi(5);
        assertEquals(1, riwayat.size());
        assertEquals("TUTUP", riwayat.get(0).status());
        assertEquals(-10_000, riwayat.get(0).selisih());

        // ---------- 10) Audit trail ----------
        assertTrue(auditLogDao.terbaru(50).stream().anyMatch(a -> a.getAksi().equals("VOID_PENJUALAN")));
        assertTrue(auditLogDao.terbaru(50).stream().anyMatch(a -> a.getAksi().equals("STOCK_OPNAME")));
        assertTrue(auditLogDao.terbaru(50).stream().anyMatch(a -> a.getAksi().equals("EDIT_MASTER")));
    }

    private Kategori kategori(String nama, String warna) {
        Kategori k = new Kategori();
        k.setNama(nama);
        k.setWarnaHex(warna);
        k.setUrutan(1);
        return k;
    }
}
