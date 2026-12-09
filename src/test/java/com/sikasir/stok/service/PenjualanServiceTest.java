package com.sikasir.stok.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import com.sikasir.stok.dao.PenjualanDao;
import com.sikasir.stok.dao.ProdukDao;
import com.sikasir.stok.dao.SesiKasirDao;
import com.sikasir.stok.db.Koneksi;
import com.sikasir.stok.db.Skema;
import com.sikasir.stok.model.Penjualan;
import com.sikasir.stok.model.PenjualanDetail;
import com.sikasir.stok.model.Produk;
import com.sikasir.stok.model.SesiKasir;
import com.sikasir.stok.util.TanggalWaktu;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PenjualanServiceTest {

    @TempDir
    Path tempDir;

    private String url;
    private Connection conn;               // koneksi pemantau untuk asersi
    private PenjualanService service;
    private ProdukDao produkDao;
    private PenjualanDao penjualanDao;
    private SesiKasirDao sesiDao;
    private long kategoriId = -1;

    @BeforeEach
    void siapkan() throws SQLException {
        url = "jdbc:sqlite:" + tempDir.resolve("test-penjualan.db");
        try (Connection bootstrap = Koneksi.buka(url)) {
            Skema.inisialisasi(bootstrap);
        }
        conn = Koneksi.buka(url);
        service = new PenjualanService(() -> Koneksi.buka(url));
        produkDao = new ProdukDao(conn);
        penjualanDao = new PenjualanDao(conn);
        sesiDao = new SesiKasirDao(conn);
    }

    @AfterEach
    void bersihkan() throws SQLException {
        conn.close();
    }

    private long buatProduk(String nama, int stok, long hargaJual, long hpp) throws SQLException {
        if (kategoriId < 0) {
            try (var ps = conn.prepareStatement("INSERT INTO kategori_produk (nama, urutan, aktif) VALUES ('Snack', 1, 1)")) {
                ps.executeUpdate();
            }
            try (var rs = conn.prepareStatement("SELECT id FROM kategori_produk ORDER BY id DESC LIMIT 1").executeQuery()) {
                rs.next();
                kategoriId = rs.getLong(1);
            }
        }
        Produk p = new Produk();
        p.setNama(nama);
        p.setKategoriId(kategoriId);
        p.setHargaJual(hargaJual);
        p.setStokPcs(stok);
        p.setHppTerkini(hpp);
        p.setStokMinimum(1);
        p.setAktif(true);
        return produkDao.insert(p);
    }

    private long bukaSesi(long modal) {
        SesiKasir sesi = new SesiKasir();
        sesi.setDibukaOlehUserId(2); // syamsu (kasir seed)
        sesi.setMulai(TanggalWaktu.sekarang());
        sesi.setModalAwal(modal);
        return sesiDao.buka(sesi);
    }

    @Test
    @DisplayName("Penjualan sukses: snapshot harga & HPP, kembalian benar, stok berkurang")
    void penjualanSukses() throws SQLException {
        long sesiId = bukaSesi(300_000);
        long p1 = buatProduk("Aqua 600 ml", 10, 400_000, 248_571);
        long p2 = buatProduk("Indomie Goreng", 10, 350_000, 265_000);

        PenjualanService.HasilPenjualan hasil = service.jual(new PenjualanService.PermintaanPenjualan(
                2, List.of(new PenjualanService.ItemKeranjang(p1, 2), new PenjualanService.ItemKeranjang(p2, 3)),
                5_000_000));

        assertEquals(sesiId, hasil.sesiId());
        assertEquals(2 * 400_000 + 3 * 350_000, hasil.total());      // 1.850.000
        assertEquals(5_000_000 - hasil.total(), hasil.kembalian());

        Penjualan tersimpan = penjualanDao.cariId(hasil.penjualanId()).orElseThrow();
        assertEquals("LUNAS", tersimpan.getStatus());
        assertEquals("TUNAI", tersimpan.getMetodeBayar());

        List<PenjualanDetail> detail = penjualanDao.detailUntuk(hasil.penjualanId());
        assertEquals(2, detail.size());
        for (PenjualanDetail d : detail) {
            if (d.getProdukId() == p1) {
                assertEquals(400_000, d.getHargaJualSatuan());
                assertEquals(248_571, d.getHppSatuanSnapshot());
                assertEquals("Aqua 600 ml", d.getNamaProdukSnapshot());
            } else {
                assertEquals(265_000, d.getHppSatuanSnapshot());
            }
        }
        assertEquals(8, produkDao.cariId(p1).orElseThrow().getStokPcs());
        assertEquals(7, produkDao.cariId(p2).orElseThrow().getStokPcs());
    }

    @Test
    @DisplayName("struk: transaksi + detail + nama kasir; transaksi tak dikenal ditolak")
    void strukLengkap() throws SQLException {
        bukaSesi(300_000);
        long p = buatProduk("Teh Pucuk Harum", 10, 450_000, 310_000);
        PenjualanService.HasilPenjualan hasil = service.jual(new PenjualanService.PermintaanPenjualan(
                2, List.of(new PenjualanService.ItemKeranjang(p, 1)), 500_000));

        PenjualanService.StrukPenjualan struk = service.struk(hasil.penjualanId());
        assertEquals(hasil.penjualanId(), struk.penjualan().getId());
        assertEquals(1, struk.detail().size());
        assertEquals("Teh Pucuk Harum", struk.detail().get(0).getNamaProdukSnapshot());
        assertEquals("Syamsu Rizal", struk.kasir());
        assertThrows(ServiceException.class, () -> service.struk(9_999));
    }

    @Test
    @DisplayName("Anti stok-minus: transaksi melebihi stok ditolak seluruhnya (rollback)")
    void stokKurangDitolak() throws SQLException {
        bukaSesi(300_000);
        long p1 = buatProduk("Ultra Milk", 5, 700_000, 520_000);

        ServiceException e = assertThrows(ServiceException.class, () -> service.jual(
                new PenjualanService.PermintaanPenjualan(2,
                        List.of(new PenjualanService.ItemKeranjang(p1, 6)), 5_000_000)));
        assertTrue(e.getMessage().contains("tidak cukup"));

        assertTrue(penjualanDao.perSesi(sesiAktifId()).isEmpty(), "tidak boleh ada transaksi tersimpan");
        assertEquals(5, produkDao.cariId(p1).orElseThrow().getStokPcs());
    }

    @Test
    @DisplayName("Tanpa sesi AKTIF: penjualan ditolak")
    void tanpaSesiDitolak() throws SQLException {
        long p1 = buatProduk("Chitato", 10, 1_150_000, 890_000);
        ServiceException e = assertThrows(ServiceException.class, () -> service.jual(
                new PenjualanService.PermintaanPenjualan(2,
                        List.of(new PenjualanService.ItemKeranjang(p1, 1)), 2_000_000)));
        assertTrue(e.getMessage().contains("sesi kas"));
    }

    @Test
    @DisplayName("Bayar tunai kurang dari total ditolak")
    void bayarKurangDitolak() throws SQLException {
        bukaSesi(300_000);
        long p1 = buatProduk("Roma Malkist", 10, 900_000, 680_000);
        assertThrows(ServiceException.class, () -> service.jual(
                new PenjualanService.PermintaanPenjualan(2,
                        List.of(new PenjualanService.ItemKeranjang(p1, 1)), 850_000)));
    }

    @Test
    @DisplayName("Keranjang kosong dan qty 0 ditolak")
    void keranjangTidakValid() throws SQLException {
        bukaSesi(300_000);
        assertThrows(ServiceException.class, () -> service.jual(
                new PenjualanService.PermintaanPenjualan(2, List.of(), 100_000)));
        long p1 = buatProduk("Kecap Bango", 10, 1_400_000, 1_080_000);
        assertThrows(ServiceException.class, () -> service.jual(
                new PenjualanService.PermintaanPenjualan(2,
                        List.of(new PenjualanService.ItemKeranjang(p1, 0)), 100_000)));
    }

    @Test
    @DisplayName("Produk duplikat di keranjang digabung")
    void duplikatDigabung() throws SQLException {
        bukaSesi(300_000);
        long p1 = buatProduk("Beras Ramos", 10, 7_400_000, 6_500_000);
        PenjualanService.HasilPenjualan hasil = service.jual(new PenjualanService.PermintaanPenjualan(
                2, List.of(new PenjualanService.ItemKeranjang(p1, 1), new PenjualanService.ItemKeranjang(p1, 2)),
                30_000_000));
        assertEquals(3 * 7_400_000, hasil.total());
        assertEquals(7, produkDao.cariId(p1).orElseThrow().getStokPcs());
        assertEquals(1, penjualanDao.detailUntuk(hasil.penjualanId()).size());
    }

    @Test
    @DisplayName("riwayatSesi hanya memuat transaksi sesi itu; nomorBerikutnya = id terakhir + 1")
    void riwayatSesiDanNomorBerikutnya() throws SQLException {
        long sesiPertama = bukaSesi(100_000);
        long p1 = buatProduk("Aqua 600 ml", 10, 400_000, 248_571);
        service.jual(new PenjualanService.PermintaanPenjualan(2,
                List.of(new PenjualanService.ItemKeranjang(p1, 1)), 1_000_000));
        sesiDao.tutup(sesiPertama, 140_000, 0, null, 2, TanggalWaktu.sekarang());

        long sesiKedua = bukaSesi(140_000);
        PenjualanService.HasilPenjualan hasil = service.jual(new PenjualanService.PermintaanPenjualan(2,
                List.of(new PenjualanService.ItemKeranjang(p1, 2)), 1_000_000));

        List<Penjualan> riwayat = service.riwayatSesi(sesiKedua);
        assertEquals(1, riwayat.size());
        assertEquals(hasil.penjualanId(), riwayat.get(0).getId());
        assertEquals(hasil.penjualanId() + 1, service.nomorBerikutnya());
    }

    private long sesiAktifId() {
        return sesiDao.sesiAktif().orElseThrow().getId();
    }
}
