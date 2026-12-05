package com.sikasir.stok.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import com.sikasir.stok.dao.AuditLogDao;
import com.sikasir.stok.dao.ProdukDao;
import com.sikasir.stok.dao.UserDao;
import com.sikasir.stok.db.DbException;
import com.sikasir.stok.db.Koneksi;
import com.sikasir.stok.db.Tx;
import com.sikasir.stok.model.AuditLog;
import com.sikasir.stok.model.Produk;
import com.sikasir.stok.util.TanggalWaktu;

/**
 * Stock opname: penyesuaian stok ke hasil hitung fisik.
 *
 * <p>Aturan (PLAN F2.6, §3.4 #6):
 * <ul>
 *   <li>Kerugian = |selisih| × HPP saat opname — SELALU positif, dan hanya untuk selisih kurang;
 *       selisih 0/lebih → kerugian 0 (surplus hanya tercatat di audit).</li>
 *   <li>Stok produk disetel ke jumlah fisik hasil hitung.</li>
 *   <li>Setiap baris dicatat ke audit_log (aksi {@code STOCK_OPNAME}) dengan detail JSON
 *       {@code stok_sistem, stok_fisik, selisih_pcs, hpp_sen_saat_opname, nilai_kerugian_sen}.</li>
 *   <li>Seluruh baris berjalan dalam satu transaksi — gagal di tengah = rollback total.</li>
 * </ul>
 */
public class OpnameService {

    private final Supplier<Connection> bukaKoneksi;

    public OpnameService() {
        this(Koneksi::buka);
    }

    /** Konstruktor paket-privat untuk pengujian. */
    OpnameService(Supplier<Connection> bukaKoneksi) {
        this.bukaKoneksi = bukaKoneksi;
    }

    /** Satu baris hitung fisik. */
    public record ItemOpname(long produkId, int stokFisik) {
    }

    /** Hasil per baris; semua nilai uang dalam sen. */
    public record HasilOpname(long produkId, String namaProduk, int stokSistem, int stokFisik,
                              int selisih, long hppSen, long kerugianSen) {
    }

    public record RingkasanOpname(List<HasilOpname> baris, long totalKerugian) {
    }

    public RingkasanOpname catat(long pelakuId, List<ItemOpname> items) {
        if (items == null || items.isEmpty()) {
            throw new ServiceException("Stok opname tidak boleh kosong.");
        }
        for (ItemOpname item : items) {
            if (item == null || item.stokFisik() < 0) {
                throw new ServiceException("Jumlah fisik tidak boleh negatif.");
            }
        }
        try (Connection koneksi = bukaKoneksi.get()) {
            return Tx.jalan(koneksi, k -> proses(pelakuId, items, k));
        } catch (SQLException e) {
            throw new DbException("Gagal membuka/menutup koneksi transaksi opname", e);
        }
    }

    private RingkasanOpname proses(long pelakuId, List<ItemOpname> items, Connection k) {
        if (new UserDao(k).cariId(pelakuId).filter(u -> u.isAktif()).isEmpty()) {
            throw new ServiceException("Pengguna pencatat opname tidak ditemukan atau nonaktif.");
        }
        ProdukDao produkDao = new ProdukDao(k);
        AuditLogDao auditLogDao = new AuditLogDao(k);

        List<HasilOpname> hasil = new ArrayList<>();
        long totalKerugian = 0;
        for (ItemOpname item : items) {
            Produk p = produkDao.cariId(item.produkId())
                    .orElseThrow(() -> new ServiceException("Produk (id " + item.produkId() + ") tidak ditemukan."));
            int sistem = p.getStokPcs();
            int selisih = item.stokFisik() - sistem;
            // kerugian hanya untuk selisih KURANG; surplus → 0 (tetap tercatat di audit)
            long kerugian = selisih < 0 ? (long) -selisih * p.getHppTerkini() : 0;

            produkDao.setStok(p.getId(), item.stokFisik());

            AuditLog log = new AuditLog();
            log.setWaktu(TanggalWaktu.sekarang());
            log.setUserId(pelakuId);
            log.setAksi("STOCK_OPNAME");
            log.setEntitas("produk");
            log.setEntitasId(p.getId());
            log.setDetail("{\"nama\":\"" + escJson(p.getNama()) + "\""
                    + ",\"stok_sistem\":" + sistem
                    + ",\"stok_fisik\":" + item.stokFisik()
                    + ",\"selisih_pcs\":" + selisih
                    + ",\"hpp_sen_saat_opname\":" + p.getHppTerkini()
                    + ",\"nilai_kerugian_sen\":" + kerugian + "}");
            auditLogDao.insert(log);

            hasil.add(new HasilOpname(p.getId(), p.getNama(), sistem, item.stokFisik(), selisih,
                    p.getHppTerkini(), kerugian));
            totalKerugian += kerugian;
        }
        return new RingkasanOpname(hasil, totalKerugian);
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
