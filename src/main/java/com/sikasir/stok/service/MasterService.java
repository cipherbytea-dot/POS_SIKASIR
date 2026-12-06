package com.sikasir.stok.service;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.logging.Logger;
import java.util.regex.Pattern;

import com.sikasir.stok.dao.AuditLogDao;
import com.sikasir.stok.dao.KategoriDao;
import com.sikasir.stok.dao.ProdukDao;
import com.sikasir.stok.dao.SupplierDao;
import com.sikasir.stok.dao.UserDao;
import com.sikasir.stok.model.AuditLog;
import com.sikasir.stok.model.Kategori;
import com.sikasir.stok.model.Produk;
import com.sikasir.stok.model.Supplier;
import com.sikasir.stok.model.User;
import com.sikasir.stok.util.HashUtil;
import com.sikasir.stok.util.TanggalWaktu;

/**
 * CRUD master data (Produk, Supplier, Kategori, Pengguna) + pencarian.
 *
 * <p>Aturan (PLAN F2.2, AGENTS, PLAN §3.4):
 * <ul>
 *   <li>Nama unik case-insensitive (produk/supplier/kategori/username).</li>
 *   <li>Harga jual wajib &gt; 0; rasio konversi boleh kosong atau &ge; 1; stok awal selalu 0.</li>
 *   <li>Penghapusan master TIDAK ADA — nonaktifkan lewat {@code aktif = 0}.</li>
 *   <li>Username disimpan lowercase (PLAN §3.4 #13); reset PIN hanya oleh PEMILIK (PLAN §3.4 #14).</li>
 *   <li>Aksi mutasi dicatat ke audit_log (aksi {@code EDIT_MASTER}); kegagalan tulis audit hanya di-log warning.</li>
 * </ul>
 */
public class MasterService {

    private static final Logger LOG = Logger.getLogger(MasterService.class.getName());
    private static final Pattern POLA_WARNA = Pattern.compile("#[0-9a-fA-F]{6}");
    private static final Pattern POLA_USERNAME = Pattern.compile("[a-z0-9_.-]{3,32}");

    private final ProdukDao produkDao;
    private final SupplierDao supplierDao;
    private final KategoriDao kategoriDao;
    private final UserDao userDao;
    private final AuditLogDao auditLogDao;
    private final AuthService authService;

    public MasterService(ProdukDao produkDao, SupplierDao supplierDao, KategoriDao kategoriDao,
                         UserDao userDao, AuditLogDao auditLogDao, AuthService authService) {
        this.produkDao = produkDao;
        this.supplierDao = supplierDao;
        this.kategoriDao = kategoriDao;
        this.userDao = userDao;
        this.auditLogDao = auditLogDao;
        this.authService = authService;
    }

    /** Ringkasan pengguna untuk layar Kelola Pengguna — tanpa hash. */
    public record PenggunaRingkas(long id, String username, String namaLengkap, String role,
                                  boolean aktif, String dibuatPada) {
        static PenggunaRingkas dari(User u) {
            return new PenggunaRingkas(u.getId(), u.getUsername(), u.getNamaLengkap(),
                    u.getRole(), u.isAktif(), u.getDibuatPada());
        }
    }

    // ---------- Produk ----------

    public Produk tambahProduk(long pelakuId, Produk masuk) {
        String nama = namaWajib(masuk.getNama(), "Nama produk");
        pastikanNamaProdukUnik(nama, 0);
        pastikanKategoriAktif(masuk.getKategoriId());
        pastikanHargaJualValid(masuk.getHargaJual());
        pastikanRasioValid(masuk.getRasioKonversi());
        pastikanStokMinimumValid(masuk.getStokMinimum());

        Produk p = new Produk();
        p.setNama(nama);
        p.setKategoriId(masuk.getKategoriId());
        p.setHargaJual(masuk.getHargaJual());
        p.setStokPcs(0);              // stok hanya masuk lewat pembelian/opname, bukan lewat form master
        p.setRasioKonversi(masuk.getRasioKonversi());
        p.setHppTerkini(0);
        p.setStokMinimum(masuk.getStokMinimum());
        p.setTanggalExpired(tanggalExpiredValid(masuk.getTanggalExpired()));
        p.setBarcode(kosongKeNull(masuk.getBarcode()));
        p.setAktif(true);
        long id = produkDao.insert(p);
        p.setId(id);
        catat(pelakuId, "produk", id, "tambah", nama);
        return p;
    }

    public Produk ubahProduk(long pelakuId, Produk masuk) {
        Produk lama = produkAda(masuk.getId());
        String nama = namaWajib(masuk.getNama(), "Nama produk");
        pastikanNamaProdukUnik(nama, lama.getId());
        pastikanKategoriAktif(masuk.getKategoriId());
        pastikanHargaJualValid(masuk.getHargaJual());
        pastikanRasioValid(masuk.getRasioKonversi());
        pastikanStokMinimumValid(masuk.getStokMinimum());

        // stokPcs & hppTerkini sengaja TIDAK diubah di sini (lewat pembelian/opname saja)
        Produk p = new Produk();
        p.setId(lama.getId());
        p.setNama(nama);
        p.setKategoriId(masuk.getKategoriId());
        p.setHargaJual(masuk.getHargaJual());
        p.setStokPcs(lama.getStokPcs());
        p.setRasioKonversi(masuk.getRasioKonversi());
        p.setHppTerkini(lama.getHppTerkini());
        p.setStokMinimum(masuk.getStokMinimum());
        p.setTanggalExpired(tanggalExpiredValid(masuk.getTanggalExpired()));
        p.setBarcode(kosongKeNull(masuk.getBarcode()));
        p.setAktif(lama.isAktif());   // status aktif hanya lewat setProdukAktif
        produkDao.ubah(p);
        catat(pelakuId, "produk", p.getId(), "ubah", nama);
        return p;
    }

    public void setProdukAktif(long pelakuId, long id, boolean aktif) {
        Produk lama = produkAda(id);
        produkDao.setAktif(id, aktif);
        catat(pelakuId, "produk", id, aktif ? "aktifkan" : "nonaktifkan", lama.getNama());
    }

    public List<Produk> cariProduk(String kata, Long kategoriId, int batas, int offset) {
        return produkDao.cari(kata, kategoriId, batas, offset);
    }

    public long hitungProduk(String kata, Long kategoriId) {
        return produkDao.hitung(kata, kategoriId);
    }

    /** Varian aktif-saja: POS dan layar Inventaris hanya menampilkan produk yang bisa dijual. */
    public List<Produk> cariProdukAktif(String kata, Long kategoriId, int batas, int offset) {
        return produkDao.cariAktif(kata, kategoriId, batas, offset);
    }

    public long hitungProdukAktif(String kata, Long kategoriId) {
        return produkDao.hitungAktif(kata, kategoriId);
    }

    // ---------- Supplier ----------

    public Supplier tambahSupplier(long pelakuId, Supplier masuk) {
        String nama = namaWajib(masuk.getNama(), "Nama supplier");
        pastikanNamaSupplierUnik(nama, 0);
        Supplier s = new Supplier();
        s.setNama(nama);
        s.setKontakTelepon(kosongKeNull(masuk.getKontakTelepon()));
        s.setAlamat(kosongKeNull(masuk.getAlamat()));
        s.setCatatan(kosongKeNull(masuk.getCatatan()));
        s.setAktif(true);
        long id = supplierDao.insert(s);
        s.setId(id);
        catat(pelakuId, "supplier", id, "tambah", nama);
        return s;
    }

    public Supplier ubahSupplier(long pelakuId, Supplier masuk) {
        Supplier lama = supplierAda(masuk.getId());
        String nama = namaWajib(masuk.getNama(), "Nama supplier");
        pastikanNamaSupplierUnik(nama, lama.getId());
        Supplier s = new Supplier();
        s.setId(lama.getId());
        s.setNama(nama);
        s.setKontakTelepon(kosongKeNull(masuk.getKontakTelepon()));
        s.setAlamat(kosongKeNull(masuk.getAlamat()));
        s.setCatatan(kosongKeNull(masuk.getCatatan()));
        s.setAktif(lama.isAktif());   // status aktif hanya lewat setSupplierAktif
        supplierDao.ubah(s);
        catat(pelakuId, "supplier", s.getId(), "ubah", nama);
        return s;
    }

    public void setSupplierAktif(long pelakuId, long id, boolean aktif) {
        Supplier lama = supplierAda(id);
        supplierDao.setAktif(id, aktif);
        catat(pelakuId, "supplier", id, aktif ? "aktifkan" : "nonaktifkan", lama.getNama());
    }

    public List<Supplier> cariSupplier(String kata) {
        return supplierDao.cari(kata);
    }

    // ---------- Kategori ----------

    public Kategori tambahKategori(long pelakuId, Kategori masuk) {
        String nama = namaWajib(masuk.getNama(), "Nama kategori");
        pastikanNamaKategoriUnik(nama, 0);
        String warna = warnaHexValid(masuk.getWarnaHex());
        Kategori k = new Kategori();
        k.setNama(nama);
        k.setWarnaHex(warna);
        k.setUrutan(masuk.getUrutan());
        k.setAktif(true);
        long id = kategoriDao.insert(k);
        k.setId(id);
        catat(pelakuId, "kategori", id, "tambah", nama);
        return k;
    }

    public Kategori ubahKategori(long pelakuId, Kategori masuk) {
        Kategori lama = kategoriAda(masuk.getId());
        String nama = namaWajib(masuk.getNama(), "Nama kategori");
        pastikanNamaKategoriUnik(nama, lama.getId());
        String warna = warnaHexValid(masuk.getWarnaHex());
        Kategori k = new Kategori();
        k.setId(lama.getId());
        k.setNama(nama);
        k.setWarnaHex(warna);
        k.setUrutan(masuk.getUrutan());
        k.setAktif(lama.isAktif());   // status aktif hanya lewat setKategoriAktif
        kategoriDao.ubah(k);
        catat(pelakuId, "kategori", k.getId(), "ubah", nama);
        return k;
    }

    public void setKategoriAktif(long pelakuId, long id, boolean aktif) {
        Kategori lama = kategoriAda(id);
        kategoriDao.setAktif(id, aktif);
        catat(pelakuId, "kategori", id, aktif ? "aktifkan" : "nonaktifkan", lama.getNama());
    }

    public List<Kategori> cariKategori(String kata) {
        return kategoriDao.cari(kata);
    }

    public List<Kategori> daftarKategoriAktif() {
        return kategoriDao.aktif();
    }

    // ---------- Pengguna ----------

    public List<PenggunaRingkas> cariPengguna(String kata) {
        return userDao.cari(kata).stream().map(PenggunaRingkas::dari).toList();
    }

    public PenggunaRingkas tambahPengguna(long pelakuId, String username, String namaLengkap,
                                          String role, char[] pin, char[] sandi) {
        wajibPemilikAktif(pelakuId, "menambah pengguna");
        String user = usernameDinormalisasi(username);
        String nama = namaWajib(namaLengkap, "Nama lengkap");
        String peran = peranValid(role);
        validasiPin(pin);
        if (userDao.cariUsername(user).isPresent()) {
            throw new ServiceException("Username '" + user + "' sudah dipakai.");
        }
        String sandiHash = sandiUntukPeranBaru(peran, sandi);

        User u = new User();
        u.setUsername(user);
        u.setNamaLengkap(nama);
        u.setRole(peran);
        u.setPasswordHash(sandiHash);
        u.setPinHash(HashUtil.hash(pin));
        u.setAktif(true);
        u.setDibuatPada(TanggalWaktu.sekarang());
        long id = userDao.insert(u);
        catat(pelakuId, "pengguna", id, "tambah", user);
        return PenggunaRingkas.dari(userDao.cariId(id).orElseThrow());
    }

    /** Hanya mengubah nama lengkap; username & peran tidak bisa diubah setelah akun dibuat. */
    public PenggunaRingkas ubahPengguna(long pelakuId, long id, String namaLengkap) {
        wajibPemilikAktif(pelakuId, "mengubah pengguna");
        User lama = penggunaAda(id);
        String nama = namaWajib(namaLengkap, "Nama lengkap");
        // kosongkan kolom lain lewat DAO khusus agar username/role/hash tidak tersentuh
        userDao.ubahNamaLengkap(id, nama);
        catat(pelakuId, "pengguna", id, "ubah", lama.getUsername());
        return PenggunaRingkas.dari(userDao.cariId(id).orElseThrow());
    }

    public void setPenggunaAktif(long pelakuId, long id, boolean aktif) {
        wajibPemilikAktif(pelakuId, "mengubah status pengguna");
        User target = penggunaAda(id);
        if (!aktif && id == pelakuId) {
            // Invarian: selalu ada minimal satu PEMILIK aktif — pemanggil sendiri (PEMILIK aktif) tidak bisa menonaktifkan dirinya
            throw new ServiceException("Tidak bisa menonaktifkan akun yang sedang dipakai.");
        }
        userDao.setAktif(id, aktif);
        catat(pelakuId, "pengguna", id, aktif ? "aktifkan" : "nonaktifkan", target.getUsername());
    }

    /**
     * Kelola pengguna hanya untuk PEMILIK aktif (layar Pengaturan ada di MENU OWNER).
     * {@code AuthService.resetPin} sengaja tidak memeriksa peran; penjagaan ada di sini.
     */
    private void wajibPemilikAktif(long pemanggilId, String aksi) {
        User pemanggil = penggunaAda(pemanggilId);
        if (!pemanggil.isAktif() || !"PEMILIK".equals(pemanggil.getRole())) {
            throw new ServiceException("Hanya PEMILIK yang boleh " + aksi + ".");
        }
    }

    /**
     * Reset PIN pengguna lain — hanya boleh dipanggil oleh PEMILIK aktif (PLAN §3.4 #14).
     * {@code AuthService.resetPin} tidak memeriksa peran; penjagaan ada di sini.
     */
    public void resetPin(long pemanggilId, long targetId, char[] pinBaru) {
        wajibPemilikAktif(pemanggilId, "mereset PIN");
        authService.resetPin(targetId, pinBaru);
        User target = penggunaAda(targetId);
        catat(pemanggilId, "pengguna", targetId, "reset_pin", target.getUsername());
    }

    // ---------- Validasi & util internal ----------

    private Produk produkAda(long id) {
        return produkDao.cariId(id).orElseThrow(() -> new ServiceException("Produk tidak ditemukan."));
    }

    private Supplier supplierAda(long id) {
        return supplierDao.cariId(id).orElseThrow(() -> new ServiceException("Supplier tidak ditemukan."));
    }

    private Kategori kategoriAda(long id) {
        return kategoriDao.cariId(id).orElseThrow(() -> new ServiceException("Kategori tidak ditemukan."));
    }

    private User penggunaAda(long id) {
        return userDao.cariId(id).orElseThrow(() -> new ServiceException("Pengguna tidak ditemukan."));
    }

    private static String namaWajib(String nama, String label) {
        String bersih = nama == null ? "" : nama.trim();
        if (bersih.isEmpty()) {
            throw new ServiceException(label + " wajib diisi.");
        }
        return bersih;
    }

    private void pastikanNamaProdukUnik(String nama, long kecualiId) {
        Optional<Produk> sama = produkDao.cariNama(nama);
        if (sama.isPresent() && sama.get().getId() != kecualiId) {
            throw new ServiceException("Nama produk '" + nama + "' sudah dipakai.");
        }
    }

    private void pastikanNamaSupplierUnik(String nama, long kecualiId) {
        Optional<Supplier> sama = supplierDao.cariNama(nama);
        if (sama.isPresent() && sama.get().getId() != kecualiId) {
            throw new ServiceException("Nama supplier '" + nama + "' sudah dipakai.");
        }
    }

    private void pastikanNamaKategoriUnik(String nama, long kecualiId) {
        Optional<Kategori> sama = kategoriDao.cariNama(nama);
        if (sama.isPresent() && sama.get().getId() != kecualiId) {
            throw new ServiceException("Nama kategori '" + nama + "' sudah dipakai.");
        }
    }

    private void pastikanKategoriAktif(long kategoriId) {
        Kategori k = kategoriAda(kategoriId);
        if (!k.isAktif()) {
            throw new ServiceException("Kategori '" + k.getNama() + "' nonaktif. Pilih kategori lain.");
        }
    }

    private static void pastikanHargaJualValid(long hargaJual) {
        if (hargaJual <= 0) {
            throw new ServiceException("Harga jual harus lebih dari 0.");
        }
    }

    private static void pastikanRasioValid(Integer rasio) {
        if (rasio != null && rasio < 1) {
            throw new ServiceException("Rasio konversi (pcs per dus) minimal 1.");
        }
    }

    private static void pastikanStokMinimumValid(int stokMinimum) {
        if (stokMinimum < 0) {
            throw new ServiceException("Stok minimum tidak boleh negatif.");
        }
    }

    private String warnaHexValid(String warna) {
        String bersih = kosongKeNull(warna);
        if (bersih != null && !POLA_WARNA.matcher(bersih).matches()) {
            throw new ServiceException("Warna harus berformat #RRGGBB (contoh #1B61C9).");
        }
        return bersih;
    }

    private static String usernameDinormalisasi(String username) {
        String bersih = username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
        if (!POLA_USERNAME.matcher(bersih).matches()) {
            throw new ServiceException("Username harus 3–32 karakter: huruf kecil, angka, titik, strip, underscore.");
        }
        return bersih;
    }

    private static String peranValid(String role) {
        String r = role == null ? "" : role.trim().toUpperCase(Locale.ROOT);
        if (!"KASIR".equals(r) && !"PEMILIK".equals(r)) {
            throw new ServiceException("Peran pengguna harus KASIR atau PEMILIK.");
        }
        return r;
    }

    private static void validasiPin(char[] pin) {
        if (pin == null || pin.length != 6) {
            throw new ServiceException("PIN harus tepat 6 digit angka.");
        }
        for (char c : pin) {
            if (!Character.isDigit(c)) {
                throw new ServiceException("PIN harus tepat 6 digit angka.");
            }
        }
    }

    private static String sandiUntukPeranBaru(String peran, char[] sandi) {
        if ("KASIR".equals(peran)) {
            if (sandi != null && sandi.length > 0) {
                throw new ServiceException("Kasir hanya memakai PIN, tidak memakai kata sandi.");
            }
            return null; // kasir hanya pakai PIN
        }
        if (sandi == null || sandi.length < 8) {
            throw new ServiceException("Kata sandi PEMILIK minimal 8 karakter.");
        }
        return HashUtil.hash(sandi);
    }

    private static String tanggalExpiredValid(String tanggal) {
        String bersih = kosongKeNull(tanggal);
        if (bersih == null) {
            return null;
        }
        try {
            LocalDate.parse(bersih);
            return bersih;
        } catch (DateTimeParseException e) {
            throw new ServiceException("Format tanggal kedaluwarsa harus YYYY-MM-DD.");
        }
    }

    private static String kosongKeNull(String teks) {
        if (teks == null) {
            return null;
        }
        String bersih = teks.trim();
        return bersih.isEmpty() ? null : bersih;
    }

    private void catat(long pelakuId, String entitas, long entitasId, String operasi, String nama) {
        AuditLog log = new AuditLog();
        log.setWaktu(TanggalWaktu.sekarang());
        log.setUserId(pelakuId);
        log.setAksi("EDIT_MASTER");
        log.setEntitas(entitas);
        log.setEntitasId(entitasId);
        log.setDetail("{\"operasi\":\"" + escJson(operasi) + "\",\"nama\":\"" + escJson(nama) + "\"}");
        try {
            auditLogDao.insert(log);
        } catch (RuntimeException e) {
            // audit gagal tidak boleh melumpuhkan operasi master; kesalahan tetap tercatat di log aplikasi
            LOG.warning("Gagal menulis audit EDIT_MASTER: " + e.getMessage());
        }
    }

    private static String escJson(String s) {
        StringBuilder sb = new StringBuilder(s.length() + 16);
        for (char c : s.toCharArray()) {
            switch (c) {
                case '\\' -> sb.append("\\\\");
                case '"' -> sb.append("\\\"");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.toString();
    }
}
