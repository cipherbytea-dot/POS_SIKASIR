package com.sikasir.stok.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import com.sikasir.stok.dao.AuditLogDao;
import com.sikasir.stok.dao.KategoriDao;
import com.sikasir.stok.dao.ProdukDao;
import com.sikasir.stok.dao.SupplierDao;
import com.sikasir.stok.dao.UserDao;
import com.sikasir.stok.db.Koneksi;
import com.sikasir.stok.db.Skema;
import com.sikasir.stok.model.AuditLog;
import com.sikasir.stok.model.Kategori;
import com.sikasir.stok.model.Produk;
import com.sikasir.stok.model.Supplier;
import com.sikasir.stok.model.User;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MasterServiceTest {

    private Connection conn;
    private ProdukDao produkDao;
    private SupplierDao supplierDao;
    private KategoriDao kategoriDao;
    private UserDao userDao;
    private AuditLogDao auditLogDao;
    private MasterService service;

    private static final long PEMILIK = 1;  // fulan (seed)
    private static final long KASIR = 2;    // syamsu (seed)

    @BeforeEach
    void siapkan() {
        conn = Koneksi.buka("jdbc:sqlite::memory:");
        Skema.inisialisasi(conn);
        produkDao = new ProdukDao(conn);
        supplierDao = new SupplierDao(conn);
        kategoriDao = new KategoriDao(conn);
        userDao = new UserDao(conn);
        auditLogDao = new AuditLogDao(conn);
        service = new MasterService(produkDao, supplierDao, kategoriDao, userDao, auditLogDao,
                new AuthService(userDao, auditLogDao));
    }

    @AfterEach
    void bersihkan() throws SQLException {
        conn.close();
    }

    private Kategori buatKategori(String nama) {
        Kategori k = new Kategori();
        k.setNama(nama);
        k.setUrutan(1);
        k.setAktif(true);
        return kategoriDao.insert(k) > 0 ? kategoriDao.cariNama(nama).orElseThrow() : null;
    }

    private Produk produkBaru(long kategoriId, String nama) {
        Produk p = new Produk();
        p.setNama(nama);
        p.setKategoriId(kategoriId);
        p.setHargaJual(400_000); // Rp 4.000
        p.setRasioKonversi(24);
        p.setStokMinimum(10);
        return p;
    }

    private List<AuditLog> auditMaster() {
        return auditLogDao.terbaru(100).stream()
                .filter(a -> a.getAksi().equals("EDIT_MASTER"))
                .toList();
    }

    // ---------- Produk ----------

    @Test
    @DisplayName("Tambah produk: stok 0, hpp 0, aktif; audit EDIT_MASTER tertulis")
    void tambahProdukOk() {
        Kategori k = buatKategori("Minuman");
        Produk p = service.tambahProduk(PEMILIK, produkBaru(k.getId(), "Aqua 600 ml"));

        assertEquals(0, p.getStokPcs());
        assertEquals(0, p.getHppTerkini());
        assertTrue(p.isAktif());
        assertEquals(1, auditMaster().size());
        assertTrue(auditMaster().get(0).getDetail().contains("\"nama\":\"Aqua 600 ml\""));
    }

    @Test
    @DisplayName("Nama produk duplikat (beda kapital) ditolak")
    void namaProdukDuplikat() {
        Kategori k = buatKategori("Minuman");
        service.tambahProduk(PEMILIK, produkBaru(k.getId(), "Aqua 600 ml"));
        assertThrows(ServiceException.class,
                () -> service.tambahProduk(PEMILIK, produkBaru(k.getId(), "aqua 600 ml")));
    }

    @Test
    @DisplayName("Harga jual 0 ditolak; rasio 0 ditolak; rasio kosong diterima")
    void validasiProduk() {
        Kategori k = buatKategori("Minuman");
        Produk gratis = produkBaru(k.getId(), "Produk Gratis");
        gratis.setHargaJual(0);
        assertThrows(ServiceException.class, () -> service.tambahProduk(PEMILIK, gratis));

        Produk rasioNol = produkBaru(k.getId(), "Produk Rasio Nol");
        rasioNol.setRasioKonversi(0);
        assertThrows(ServiceException.class, () -> service.tambahProduk(PEMILIK, rasioNol));

        Produk tanpaRasio = produkBaru(k.getId(), "Produk Pcs Saja");
        tanpaRasio.setRasioKonversi(null);
        assertTrue(service.tambahProduk(PEMILIK, tanpaRasio).getId() > 0);
    }

    @Test
    @DisplayName("Ubah produk tidak boleh mengubah stok dan HPP")
    void ubahProdukTidakMenyentuhStokHpp() {
        Kategori k = buatKategori("Sembako");
        Produk dibuat = service.tambahProduk(PEMILIK, produkBaru(k.getId(), "Beras 5 kg"));
        // simulasikan stok & HPP hasil pembelian
        produkDao.tambahStok(dibuat.getId(), 50);
        produkDao.updateHpp(dibuat.getId(), 123_456);

        Produk ubah = produkBaru(k.getId(), "Beras Ramos 5 kg");
        ubah.setId(dibuat.getId());
        ubah.setStokPcs(999);      // dicoba diselundupkan — harus diabaikan
        ubah.setHppTerkini(1);     // dicoba diselundupkan — harus diabaikan
        service.ubahProduk(PEMILIK, ubah);

        Produk sesudah = produkDao.cariId(dibuat.getId()).orElseThrow();
        assertEquals(50, sesudah.getStokPcs());
        assertEquals(123_456, sesudah.getHppTerkini());
        assertEquals("Beras Ramos 5 kg", sesudah.getNama());
    }

    @Test
    @DisplayName("Kategori nonaktif tidak bisa dipakai produk; duplikat kategori ditolak")
    void kategoriNonaktifDanDuplikat() {
        Kategori k = buatKategori("Minuman");
        service.setKategoriAktif(PEMILIK, k.getId(), false);
        assertThrows(ServiceException.class,
                () -> service.tambahProduk(PEMILIK, produkBaru(k.getId(), "Aqua")));
        assertThrows(ServiceException.class,
                () -> service.tambahKategori(PEMILIK, kategoriBaru("minuman")));
    }

    @Test
    @DisplayName("Ubah produk dengan nama milik produk lain ditolak")
    void ubahNamaKolisi() {
        Kategori k = buatKategori("Snack");
        service.tambahProduk(PEMILIK, produkBaru(k.getId(), "Chitato"));
        Produk kedua = service.tambahProduk(PEMILIK, produkBaru(k.getId(), "Taro"));
        Produk ubah = produkBaru(k.getId(), "CHITATO");
        ubah.setId(kedua.getId());
        assertThrows(ServiceException.class, () -> service.ubahProduk(PEMILIK, ubah));
    }

    // ---------- Pencarian & wildcard ----------

    @Test
    @DisplayName("Wildcard % dan _ di input pencarian diperlakukan literal")
    void wildcardEscaped() {
        Kategori k = buatKategori("Minuman");
        service.tambahProduk(PEMILIK, produkBaru(k.getId(), "Diskon 100% Aqua"));
        service.tambahProduk(PEMILIK, produkBaru(k.getId(), "Aqua 1000 ml"));
        service.tambahProduk(PEMILIK, produkBaru(k.getId(), "Extra_Special"));
        service.tambahProduk(PEMILIK, produkBaru(k.getId(), "ExtraXSpecial"));

        assertEquals(1, service.cariProduk("100%", null, 50, 0).size());
        assertEquals("Diskon 100% Aqua", service.cariProduk("100%", null, 50, 0).get(0).getNama());
        assertEquals(1, service.cariProduk("Extra_Special", null, 50, 0).size());
    }

    @Test
    @DisplayName("Paging produk: hitung dan batas/offset bekerja")
    void pagingProduk() {
        Kategori k = buatKategori("Minuman");
        service.tambahProduk(PEMILIK, produkBaru(k.getId(), "A"));
        service.tambahProduk(PEMILIK, produkBaru(k.getId(), "B"));
        service.tambahProduk(PEMILIK, produkBaru(k.getId(), "C"));
        assertEquals(3, service.hitungProduk(null, null));
        assertEquals(2, service.cariProduk(null, null, 2, 0).size());
        assertEquals(1, service.cariProduk(null, null, 2, 2).size());
    }

    @Test
    @DisplayName("Pencarian aktif-saja tidak menampilkan produk yang sudah dinonaktifkan")
    void cariProdukAktifSaja() {
        Kategori k = buatKategori("Minuman");
        Produk aqua = service.tambahProduk(PEMILIK, produkBaru(k.getId(), "Aqua"));
        service.tambahProduk(PEMILIK, produkBaru(k.getId(), "Teh"));
        service.setProdukAktif(PEMILIK, aqua.getId(), false);

        assertEquals(2, service.hitungProduk(null, null));
        assertEquals(1, service.hitungProdukAktif(null, null));
        assertEquals(1, service.cariProdukAktif(null, null, 50, 0).size());
        assertEquals("Teh", service.cariProdukAktif(null, null, 50, 0).get(0).getNama());
    }

    // ---------- Supplier & Kategori ----------

    @Test
    @DisplayName("Supplier: tambah, duplikat ditolak, nonaktif bisa diaktifkan lagi")
    void supplierCrud() {
        Supplier s = new Supplier();
        s.setNama("PT Sumber Snack");
        Supplier dibuat = service.tambahSupplier(PEMILIK, s);
        assertTrue(dibuat.isAktif());

        Supplier lain = new Supplier();
        lain.setNama("pt sumber snack");
        assertThrows(ServiceException.class, () -> service.tambahSupplier(PEMILIK, lain));

        service.setSupplierAktif(PEMILIK, dibuat.getId(), false);
        assertFalse(supplierDao.cariId(dibuat.getId()).orElseThrow().isAktif());
        service.setSupplierAktif(PEMILIK, dibuat.getId(), true);
        assertTrue(supplierDao.cariId(dibuat.getId()).orElseThrow().isAktif());
    }

    @Test
    @DisplayName("Kategori: warna harus #RRGGBB; kosong boleh")
    void kategoriWarna() {
        Kategori oke = kategoriBaru("Warna Oke");
        oke.setWarnaHex("#1B61C9");
        assertEquals("#1B61C9", service.tambahKategori(PEMILIK, oke).getWarnaHex());

        Kategori jelek = kategoriBaru("Warna Jelek");
        jelek.setWarnaHex("biru");
        assertThrows(ServiceException.class, () -> service.tambahKategori(PEMILIK, jelek));

        Kategori tanpaWarna = kategoriBaru("Tanpa Warna");
        assertNull(service.tambahKategori(PEMILIK, tanpaWarna).getWarnaHex());
    }

    // ---------- Pengguna ----------

    @Test
    @DisplayName("Tambah kasir: PIN 6 digit, tanpa password; username dinormalisasi lowercase")
    void tambahKasir() {
        MasterService.PenggunaRingkas dibuat = service.tambahPengguna(
                PEMILIK, "  BudiR  ", "Budi Santoso", "KASIR", "123123".toCharArray(), null);
        assertEquals("budir", dibuat.username());
        User tersimpan = userDao.cariId(dibuat.id()).orElseThrow();
        assertNull(tersimpan.getPasswordHash());
        assertEquals("KASIR", tersimpan.getRole());
    }

    @Test
    @DisplayName("PEMILIK baru wajib password >= 8 dan PIN 6 digit")
    void tambahPemilikValidasi() {
        assertThrows(ServiceException.class, () -> service.tambahPengguna(
                PEMILIK, "owner2", "Owner Dua", "PEMILIK", "111111".toCharArray(), "pendek".toCharArray()));
        assertThrows(ServiceException.class, () -> service.tambahPengguna(
                PEMILIK, "owner2", "Owner Dua", "PEMILIK", "12345".toCharArray(), "password-aman".toCharArray()));
        MasterService.PenggunaRingkas ok = service.tambahPengguna(
                PEMILIK, "owner2", "Owner Dua", "PEMILIK", "654321".toCharArray(), "password-aman".toCharArray());
        assertEquals("PEMILIK", ok.role());
    }

    @Test
    @DisplayName("Username duplikat (case-insensitive) ditolak; format username divalidasi")
    void usernameDuplikatDanFormat() {
        service.tambahPengguna(PEMILIK, "kasirbaru", "Kasir Baru", "KASIR", "123123".toCharArray(), null);
        assertThrows(ServiceException.class, () -> service.tambahPengguna(
                PEMILIK, "KASIRBARU", "Kasir Lain", "KASIR", "123123".toCharArray(), null));
        assertThrows(ServiceException.class, () -> service.tambahPengguna(
                PEMILIK, "spasi nama", "Nama", "KASIR", "123123".toCharArray(), null));
        assertThrows(ServiceException.class, () -> service.tambahPengguna(
                PEMILIK, "ab", "Nama", "KASIR", "123123".toCharArray(), null));
    }

    @Test
    @DisplayName("Tidak bisa menonaktifkan akun sendiri")
    void nonaktifkanDiriSendiriDitolak() {
        assertThrows(ServiceException.class, () -> service.setPenggunaAktif(PEMILIK, PEMILIK, false));
    }

    @Test
    @DisplayName("KASIR tidak bisa mengelola pengguna (tambah/ubah/nonaktif) — khusus PEMILIK")
    void kasirTidakBisaKelolaPengguna() {
        assertThrows(ServiceException.class, () -> service.tambahPengguna(
                KASIR, "kasirbaru", "Kasir Baru", "KASIR", "123123".toCharArray(), null));
        assertThrows(ServiceException.class, () -> service.tambahPengguna(
                KASIR, "ownerbaru", "Owner Baru", "PEMILIK", "654321".toCharArray(), "password-aman".toCharArray()));
        assertThrows(ServiceException.class, () -> service.ubahPengguna(KASIR, PEMILIK, "Nama Baru"));
        assertThrows(ServiceException.class, () -> service.setPenggunaAktif(KASIR, PEMILIK, false));
    }

    @Test
    @DisplayName("KASIR dengan kata sandi ditolak — kasir hanya memakai PIN")
    void kasirDenganSandiDitolak() {
        assertThrows(ServiceException.class, () -> service.tambahPengguna(
                PEMILIK, "kasir2", "Kasir Dua", "KASIR", "123123".toCharArray(), "password123".toCharArray()));
    }

    @Test
    @DisplayName("Tanggal kedaluwarsa tidak valid ditolak; valid diterima")
    void tanggalKedaluwarsaDivalidasi() {
        Kategori k = buatKategori("Minuman");
        Produk p = produkBaru(k.getId(), "Kedaluwarsa Test");
        p.setTanggalExpired("besok-besok");
        assertThrows(ServiceException.class, () -> service.tambahProduk(PEMILIK, p));

        p.setTanggalExpired("2027-06-15");
        assertEquals("2027-06-15", service.tambahProduk(PEMILIK, p).getTanggalExpired());
    }

    @Test
    @DisplayName("Nonaktifkan PEMILIK boleh bila masih ada PEMILIK aktif lain")
    void nonaktifkanSalahSatuPemilik() {
        MasterService.PenggunaRingkas kedua = service.tambahPengguna(
                PEMILIK, "owner2", "Owner Dua", "PEMILIK", "654321".toCharArray(), "password-aman".toCharArray());
        service.setPenggunaAktif(PEMILIK, kedua.id(), false);
        assertFalse(userDao.cariId(kedua.id()).orElseThrow().isAktif());
    }

    @Test
    @DisplayName("Reset PIN: KASIR ditolak; PEMILIK berhasil dan PIN baru berlaku")
    void resetPinOlehPemilik() {
        assertThrows(ServiceException.class,
                () -> service.resetPin(KASIR, KASIR, "999888".toCharArray()));

        service.resetPin(PEMILIK, KASIR, "999888".toCharArray());
        AuthService auth = new AuthService(userDao, auditLogDao);
        assertTrue(auth.masukKasir("syamsu", "999888".toCharArray()).berhasil());
        assertTrue(auditMaster().stream().anyMatch(a -> a.getDetail().contains("reset_pin")));
    }

    @Test
    @DisplayName("Audit EDIT_MASTER tercatat untuk tambah/ubah/nonaktifkan")
    void auditMasterTertulis() {
        Kategori k = service.tambahKategori(PEMILIK, kategoriBaru("Audit Test"));
        service.setKategoriAktif(PEMILIK, k.getId(), false);
        List<AuditLog> logs = auditMaster();
        assertTrue(logs.stream().anyMatch(a -> a.getDetail().contains("\"tambah\"")));
        assertTrue(logs.stream().anyMatch(a -> a.getDetail().contains("\"nonaktifkan\"")));
    }

    private Kategori kategoriBaru(String nama) {
        Kategori k = new Kategori();
        k.setNama(nama);
        k.setUrutan(1);
        return k;
    }
}
