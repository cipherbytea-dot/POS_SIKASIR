package com.sikasir.stok;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.logging.Logger;

import com.sikasir.stok.dao.AuditLogDao;
import com.sikasir.stok.dao.KategoriDao;
import com.sikasir.stok.dao.ProdukDao;
import com.sikasir.stok.dao.SupplierDao;
import com.sikasir.stok.dao.UserDao;
import com.sikasir.stok.db.Koneksi;
import com.sikasir.stok.service.AuthService;
import com.sikasir.stok.service.LaporanService;
import com.sikasir.stok.service.MasterService;
import com.sikasir.stok.service.OpnameService;
import com.sikasir.stok.service.PembelianService;
import com.sikasir.stok.service.PenjualanService;
import com.sikasir.stok.service.SeederService;
import com.sikasir.stok.service.SesiService;
import com.sikasir.stok.util.Preferensi;

/**
 * Konteks aplikasi desktop: koneksi bersama untuk layanan berbasis DAO (Auth &amp; Master)
 * plus preferensi pengguna dan service orkestrasi yang membuka koneksinya sendiri.
 *
 * <p>Koneksi bersama hanya dipakai dari worker (bukan EDT) dan ditutup saat jendela ditutup.
 * Service transaksi (Sesi, Penjualan, Pembelian, Opname, Laporan, Seeder) membuka koneksinya
 * sendiri per operasi — pola backend yang sudah teruji.
 */
public final class KonteksAplikasi {

    private static final Logger LOG = Logger.getLogger(KonteksAplikasi.class.getName());

    private final Connection koneksi;
    private final Connection koneksiMaster;
    private final AuthService auth;
    private final MasterService master;
    private final SesiService sesi;
    private final PenjualanService penjualan;
    private final PembelianService pembelian;
    private final OpnameService opname;
    private final LaporanService laporan;
    private final SeederService seeder;
    private final Preferensi preferensi;

    public KonteksAplikasi() {
        this.koneksi = Koneksi.buka();
        this.koneksiMaster = Koneksi.buka();
        this.auth = new AuthService(new UserDao(koneksi), new AuditLogDao(koneksi));
        this.master = new MasterService(new ProdukDao(koneksiMaster), new SupplierDao(koneksiMaster),
                new KategoriDao(koneksiMaster), new UserDao(koneksiMaster),
                new AuditLogDao(koneksiMaster), auth);
        this.sesi = new SesiService();
        this.penjualan = new PenjualanService();
        this.pembelian = new PembelianService();
        this.opname = new OpnameService();
        this.laporan = new LaporanService();
        this.seeder = new SeederService();
        this.preferensi = new Preferensi();
    }

    public AuthService auth() {
        return auth;
    }

    public MasterService master() {
        return master;
    }

    public SesiService sesi() {
        return sesi;
    }

    public PenjualanService penjualan() {
        return penjualan;
    }

    public PembelianService pembelian() {
        return pembelian;
    }

    public OpnameService opname() {
        return opname;
    }

    public LaporanService laporan() {
        return laporan;
    }

    public SeederService seeder() {
        return seeder;
    }

    public Preferensi preferensi() {
        return preferensi;
    }

    public void tutup() {
        tutupKoneksi(koneksi, "utama");
        tutupKoneksi(koneksiMaster, "master");
    }

    private static void tutupKoneksi(Connection k, String nama) {
        try {
            k.close();
        } catch (SQLException e) {
            LOG.warning("Gagal menutup koneksi " + nama + ": " + e.getMessage());
        }
    }
}
