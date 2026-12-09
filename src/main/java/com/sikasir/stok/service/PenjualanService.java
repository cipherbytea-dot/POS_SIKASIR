package com.sikasir.stok.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import com.sikasir.stok.dao.PenjualanDao;
import com.sikasir.stok.dao.ProdukDao;
import com.sikasir.stok.dao.SesiKasirDao;
import com.sikasir.stok.dao.UserDao;
import com.sikasir.stok.db.DbException;
import com.sikasir.stok.db.Koneksi;
import com.sikasir.stok.db.Tx;
import com.sikasir.stok.model.Penjualan;
import com.sikasir.stok.model.PenjualanDetail;
import com.sikasir.stok.model.Produk;
import com.sikasir.stok.model.SesiKasir;
import com.sikasir.stok.util.TanggalWaktu;

/**
 * Mencatat penjualan POS secara atomik.
 *
 * <p>Alur (PLAN F2.4, §3.3, §3.4):
 * <ol>
 *   <li>Wajib ada sesi AKTIF — tanpa itu transaksi ditolak.</li>
 *   <li>Keranjang kosong / qty &lt; 1 ditolak; produk duplikat digabung.</li>
 *   <li>Harga &amp; HPP di-snapshot dari master produk pada saat transaksi.</li>
 *   <li>Stok dikurangi dengan guard atomik ({@code kurangiStok}); gagal = rollback total.</li>
 *   <li>Kembalian = bayar tunai − total; bayar kurang ditolak.</li>
 * </ol>
 */
public class PenjualanService {

    private final Supplier<Connection> bukaKoneksi;

    public PenjualanService() {
        this(Koneksi::buka);
    }

    /** Konstruktor paket-privat untuk pengujian (koneksi ke database uji). */
    PenjualanService(Supplier<Connection> bukaKoneksi) {
        this.bukaKoneksi = bukaKoneksi;
    }

    /** Satu baris keranjang; harga TIDAK diterima dari klien (selalu dari master). */
    public record ItemKeranjang(long produkId, int qty) {
    }

    public record PermintaanPenjualan(long userId, List<ItemKeranjang> items, long bayarTunai) {
    }

    /** Hasil transaksi; semua nilai uang dalam sen. */
    public record HasilPenjualan(long penjualanId, long sesiId, long total, long kembalian) {
    }

    /** Data lengkap pratinjau struk (L11): transaksi + item + nama kasir. Read-only. */
    public record StrukPenjualan(Penjualan penjualan, List<PenjualanDetail> detail, String kasir) {
    }

    /**
     * Baca satu transaksi beserta detail & nama kasir untuk pratinjau struk.
     * Melempar ServiceException bila transaksi tidak ditemukan.
     */
    public StrukPenjualan struk(long penjualanId) {
        try (Connection k = bukaKoneksi.get()) {
            PenjualanDao dao = new PenjualanDao(k);
            Penjualan penjualan = dao.cariId(penjualanId)
                    .orElseThrow(() -> new ServiceException(
                            "Transaksi " + String.format("#TRX-%04d", penjualanId)
                                    + " tidak ditemukan."));
            String kasir = dao.namaKasir(penjualanId).orElse("—");
            return new StrukPenjualan(penjualan, dao.detailUntuk(penjualanId), kasir);
        } catch (SQLException e) {
            throw new DbException("Gagal membaca data struk", e);
        }
    }

    /**
     * Daftar transaksi sebuah sesi (termasuk VOID) untuk Aktivitas Terbaru dan rekap Tutup Kasir.
     * Read-only; tidak mengubah angka sesi yang sudah beku.
     */
    public List<Penjualan> riwayatSesi(long sesiId) {
        try (Connection k = bukaKoneksi.get()) {
            return new PenjualanDao(k).perSesi(sesiId);
        } catch (SQLException e) {
            throw new DbException("Gagal membaca riwayat penjualan sesi", e);
        }
    }

    /** Baris item satu transaksi (snapshot nama/harga/HPP saat transaksi). Read-only. */
    public List<PenjualanDetail> detail(long penjualanId) {
        try (Connection k = bukaKoneksi.get()) {
            return new PenjualanDao(k).detailUntuk(penjualanId);
        } catch (SQLException e) {
            throw new DbException("Gagal membaca detail penjualan", e);
        }
    }

    /** Nomor transaksi berikutnya untuk judul keranjang POS (mis. #TRX-0049). */
    public long nomorBerikutnya() {
        try (Connection k = bukaKoneksi.get()) {
            List<Penjualan> terakhir = new PenjualanDao(k).terbaru(1);
            return terakhir.isEmpty() ? 1 : terakhir.get(0).getId() + 1;
        } catch (SQLException e) {
            throw new DbException("Gagal menghitung nomor transaksi berikutnya", e);
        }
    }

    public HasilPenjualan jual(PermintaanPenjualan req) {
        if (req == null || req.items() == null || req.items().isEmpty()) {
            throw new ServiceException("Keranjang kosong — tambahkan barang terlebih dahulu.");
        }
        try (Connection koneksi = bukaKoneksi.get()) {
            return Tx.jalan(koneksi, k -> proses(req, k));
        } catch (SQLException e) {
            throw new DbException("Gagal membuka/menutup koneksi transaksi penjualan", e);
        }
    }

    private HasilPenjualan proses(PermintaanPenjualan req, Connection k) {
        SesiKasirDao sesiDao = new SesiKasirDao(k);
        ProdukDao produkDao = new ProdukDao(k);
        PenjualanDao penjualanDao = new PenjualanDao(k);

        SesiKasir sesi = sesiDao.sesiAktif()
                .orElseThrow(() -> new ServiceException("Tidak ada sesi kas aktif. Buka sesi kas terlebih dahulu di Tutup Kasir."));
        if (new UserDao(k).cariId(req.userId()).filter(u -> u.isAktif()).isEmpty()) {
            throw new ServiceException("Pengguna kasir tidak ditemukan atau nonaktif.");
        }

        // Gabung produk duplikat; pertahankan urutan kemunculan pertama
        Map<Long, Integer> qtyPerProduk = new LinkedHashMap<>();
        for (ItemKeranjang item : req.items()) {
            if (item == null || item.qty() < 1) {
                throw new ServiceException("Jumlah barang minimal 1 pcs.");
            }
            qtyPerProduk.merge(item.produkId(), item.qty(), Integer::sum);
        }

        record BarisSiap(Produk produk, int qty, long subtotal, long hpp) {
        }
        List<BarisSiap> baris = new ArrayList<>();
        long total = 0;
        for (Map.Entry<Long, Integer> entry : qtyPerProduk.entrySet()) {
            Produk p = produkDao.cariId(entry.getKey())
                    .orElseThrow(() -> new ServiceException("Produk (id " + entry.getKey() + ") tidak ditemukan."));
            if (!p.isAktif()) {
                throw new ServiceException("Produk '" + p.getNama() + "' sedang nonaktif dan tidak bisa dijual.");
            }
            int qty = entry.getValue();
            if (p.getStokPcs() < qty) {
                throw new ServiceException("Stok '" + p.getNama() + "' tidak cukup (sisa " + p.getStokPcs() + " pcs).");
            }
            long subtotal = (long) qty * p.getHargaJual();
            baris.add(new BarisSiap(p, qty, subtotal, p.getHppTerkini()));
            total += subtotal;
        }

        if (req.bayarTunai() < total) {
            throw new ServiceException("Uang tunai kurang dari total belanja.");
        }

        Penjualan nota = new Penjualan();
        nota.setUserId(req.userId());
        nota.setSesiId(sesi.getId());
        nota.setWaktu(TanggalWaktu.sekarang());
        nota.setTotal(total);
        nota.setBayarTunai(req.bayarTunai());
        nota.setKembalian(req.bayarTunai() - total);
        nota.setMetodeBayar("TUNAI");
        nota.setStatus("LUNAS");
        long penjualanId = penjualanDao.insert(nota);

        for (BarisSiap b : baris) {
            PenjualanDetail d = new PenjualanDetail();
            d.setPenjualanId(penjualanId);
            d.setProdukId(b.produk().getId());
            d.setNamaProdukSnapshot(b.produk().getNama());
            d.setQtyPcs(b.qty());
            d.setHargaJualSatuan(b.produk().getHargaJual());
            d.setSubtotal(b.subtotal());
            d.setHppSatuanSnapshot(b.hpp());
            penjualanDao.insertDetail(d);
            // Guard atomik anti stok-minus; gagal = rollback seluruh transaksi
            if (!produkDao.kurangiStok(b.produk().getId(), b.qty())) {
                throw new ServiceException("Stok '" + b.produk().getNama() + "' berubah saat transaksi. Coba lagi.");
            }
        }
        return new HasilPenjualan(penjualanId, sesi.getId(), total, nota.getKembalian());
    }
}
