package com.sikasir.stok.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.sikasir.stok.dao.AuditLogDao;
import com.sikasir.stok.dao.LaporanDao;
import com.sikasir.stok.dao.ProdukDao;
import com.sikasir.stok.dao.SesiKasirDao;
import com.sikasir.stok.dao.UserDao;
import com.sikasir.stok.db.DbException;
import com.sikasir.stok.db.Koneksi;
import com.sikasir.stok.model.AuditLog;
import com.sikasir.stok.model.Produk;
import com.sikasir.stok.model.SesiKasir;
import com.sikasir.stok.model.User;
import com.sikasir.stok.util.TanggalWaktu;

/**
 * Laporan untuk pemilik (L08/L09). Semua nilai uang dalam sen.
 *
 * <p>Aturan (PLAN F2.7, §3.4):
 * <ul>
 *   <li>Laba/rugi dari snapshot di penjualan_detail; transaksi VOID dikecualikan.</li>
 *   <li>Kerugian susut/rusak = Σ nilai_kerugian_sen dari audit STOCK_OPNAME pada rentang.</li>
 *   <li>Laba setelah susut = laba kotor − kerugian susut.</li>
 *   <li>Kedaluwarsa: ambang dari hari ini (Dashboard ≤ 7 hari; laporan ≤ 14 hari — parameter pemanggil).</li>
 * </ul>
 */
public class LaporanService {

    private final Supplier<Connection> bukaKoneksi;

    public LaporanService() {
        this(Koneksi::buka);
    }

    /** Konstruktor paket-privat untuk pengujian. */
    LaporanService(Supplier<Connection> bukaKoneksi) {
        this.bukaKoneksi = bukaKoneksi;
    }

    public record RingkasanLabaRugi(long omzet, long hpp, long labaKotor,
                                    long kerugianSusut, long labaSetelahSusut, long jumlahTransaksi) {
    }

    public record OmzetPerHari(String tanggal, long omzet) {
    }

    public record LabaKategori(String kategori, long omzet, long laba) {
    }

    public record RekapNota(long id, String tanggal, String nomorNota, String supplier,
                            int jumlahItem, int totalPcs, long totalBayar, String petugas) {
    }

    public record RekapPembelian(List<RekapNota> nota, long totalPembelian, int jumlahNota, int totalPcs) {
    }

    public record StokKedaluwarsa(long produkId, String nama, String tanggalExpired,
                                  int stok, long hppSen, long nilaiPersediaan) {
    }

    public record RingkasanSesi(long sesiId, String mulai, String selesai, String status,
                                long modalAwal, long tunai, long pengeluaran, long penyesuaianVoid,
                                Long uangFisik, Long selisih, String catatanSelisih) {
    }

    private static final Pattern NILAI_RUGI = Pattern.compile("\"nilai_kerugian_sen\":(\\d+)");

    public RingkasanLabaRugi labaRugi(LocalDate dari, LocalDate sampai) {
        periksaRentang(dari, sampai);
        try (Connection k = bukaKoneksi.get()) {
            LaporanDao dao = new LaporanDao(k);
            LaporanDao.LabaRugiRow row = dao.labaRugi(dari.toString(), sampai.toString());
            long labaKotor = row.omzet() - row.hpp();
            long susut = susutDalamRentang(dao, dari, sampai);
            return new RingkasanLabaRugi(row.omzet(), row.hpp(), labaKotor, susut,
                    labaKotor - susut, row.jumlahTransaksi());
        } catch (SQLException e) {
            throw new DbException("Gagal menghitung laba/rugi", e);
        }
    }

    public List<OmzetPerHari> omzetHarian(LocalDate dari, LocalDate sampai) {
        periksaRentang(dari, sampai);
        try (Connection k = bukaKoneksi.get()) {
            return new LaporanDao(k).omzetHarian(dari.toString(), sampai.toString()).stream()
                    .map(r -> new OmzetPerHari(r.tanggal(), r.omzet()))
                    .toList();
        } catch (SQLException e) {
            throw new DbException("Gagal menghitung omzet harian", e);
        }
    }

    public List<LabaKategori> labaPerKategori(LocalDate dari, LocalDate sampai) {
        periksaRentang(dari, sampai);
        try (Connection k = bukaKoneksi.get()) {
            return new LaporanDao(k).labaPerKategori(dari.toString(), sampai.toString()).stream()
                    .map(r -> new LabaKategori(r.kategori(), r.omzet(), r.laba()))
                    .toList();
        } catch (SQLException e) {
            throw new DbException("Gagal menghitung laba per kategori", e);
        }
    }

    public RekapPembelian rekapPembelian(LocalDate dari, LocalDate sampai) {
        periksaRentang(dari, sampai);
        try (Connection k = bukaKoneksi.get()) {
            List<RekapNota> nota = new LaporanDao(k).rekapPembelian(dari.toString(), sampai.toString()).stream()
                    .map(r -> new RekapNota(r.id(), r.tanggal(), r.nomorNota(), r.supplier(),
                            r.jumlahItem(), r.totalPcs(), r.totalBayar(), r.petugas()))
                    .toList();
            long total = nota.stream().mapToLong(RekapNota::totalBayar).sum();
            int pcs = nota.stream().mapToInt(RekapNota::totalPcs).sum();
            return new RekapPembelian(nota, total, nota.size(), pcs);
        } catch (SQLException e) {
            throw new DbException("Gagal membaca rekap pembelian", e);
        }
    }

    public List<StokKedaluwarsa> stokKedaluwarsa(int dalamHari) {
        if (dalamHari < 0) {
            throw new ServiceException("Ambang hari kedaluwarsa tidak boleh negatif.");
        }
        String batas = TanggalWaktu.tanggalSekarang().plusDays(dalamHari).toString();
        try (Connection k = bukaKoneksi.get()) {
            return new LaporanDao(k).stokKedaluwarsa(batas).stream()
                    .map(r -> new StokKedaluwarsa(r.produkId(), r.nama(), r.tanggalExpired(),
                            r.stok(), r.hppSen(), (long) r.stok() * r.hppSen()))
                    .toList();
        } catch (SQLException e) {
            throw new DbException("Gagal membaca stok kedaluwarsa", e);
        }
    }

    public long valuasiPersediaan() {
        try (Connection k = bukaKoneksi.get()) {
            return new LaporanDao(k).valuasiPersediaan();
        } catch (SQLException e) {
            throw new DbException("Gagal menghitung valuasi persediaan", e);
        }
    }

    /** Ringkasan inventaris untuk KPI Dashboard kasir & layar Inventaris. */
    public record RingkasanInventaris(int skuAktif, long totalPcs, long valuasi,
                                      int menipis, int habis, int dekatKedaluwarsa) {
    }

    /** Satu baris jejak audit, lengkap dengan username pelaku (null bila sistem/anonymous). */
    public record JejakAudit(long id, String waktu, Long userId, String pengguna, String aksi,
                             String entitas, Long entitasId, String detail) {
    }

    /**
     * Jejak audit terbaru (append-only). Username di-resolve sekali dari tabel users supaya
     * tabel audit tidak perlu diubah dan tetap murni append-only.
     */
    public List<JejakAudit> jejakAudit(int batas) {
        if (batas < 1) {
            throw new ServiceException("Batas baris audit minimal 1.");
        }
        try (Connection k = bukaKoneksi.get()) {
            Map<Long, String> namaPengguna = new HashMap<>();
            for (User u : new UserDao(k).cari("")) {
                namaPengguna.put(u.getId(), u.getUsername());
            }
            List<JejakAudit> hasil = new ArrayList<>();
            for (AuditLog log : new AuditLogDao(k).terbaru(batas)) {
                String pengguna = log.getUserId() == null ? null : namaPengguna.get(log.getUserId());
                hasil.add(new JejakAudit(log.getId(), log.getWaktu(), log.getUserId(), pengguna,
                        log.getAksi(), log.getEntitas(), log.getEntitasId(), log.getDetail()));
            }
            return hasil;
        } catch (SQLException e) {
            throw new DbException("Gagal membaca jejak audit", e);
        }
    }

    /**
     * Hitung ringkasan inventaris dari produk AKTIF. Stok tepat di ambang minimum dihitung
     * menipis; stok 0 dihitung habis; kedaluwarsa mencakup yang sudah lewat maupun ≤ ambang hari.
     */
    public RingkasanInventaris ringkasanInventaris(int ambangKedaluwarsaHari) {
        if (ambangKedaluwarsaHari < 0) {
            throw new ServiceException("Ambang hari kedaluwarsa tidak boleh negatif.");
        }
        String batas = TanggalWaktu.tanggalSekarang().plusDays(ambangKedaluwarsaHari).toString();
        try (Connection k = bukaKoneksi.get()) {
            List<Produk> semua = new ProdukDao(k).cariAktif(null, null, Integer.MAX_VALUE, 0);
            long totalPcs = 0;
            long valuasi = 0;
            int menipis = 0;
            int habis = 0;
            int dekat = 0;
            for (Produk p : semua) {
                totalPcs += p.getStokPcs();
                valuasi += (long) p.getStokPcs() * p.getHppTerkini();
                if (p.getStokPcs() == 0) {
                    habis++;
                } else if (p.getStokPcs() <= p.getStokMinimum()) {
                    menipis++;
                }
                if (p.getTanggalExpired() != null && p.getTanggalExpired().compareTo(batas) <= 0) {
                    dekat++;
                }
            }
            return new RingkasanInventaris(semua.size(), totalPcs, valuasi, menipis, habis, dekat);
        } catch (SQLException e) {
            throw new DbException("Gagal menghitung ringkasan inventaris", e);
        }
    }

    /** Riwayat sesi kas (untuk tab Rekonsiliasi Kas). AKTIF diurutkan teratas. */
    public List<RingkasanSesi> riwayatRekonsiliasi(int batas) {
        if (batas < 1) {
            throw new ServiceException("Batas baris riwayat minimal 1.");
        }
        try (Connection k = bukaKoneksi.get()) {
            List<RingkasanSesi> hasil = new ArrayList<>();
            for (SesiKasir s : new SesiKasirDao(k).riwayat(batas)) {
                long tunai = new com.sikasir.stok.dao.PenjualanDao(k).perSesi(s.getId()).stream()
                        .filter(p -> "LUNAS".equals(p.getStatus()))
                        .mapToLong(com.sikasir.stok.model.Penjualan::getTotal)
                        .sum();
                hasil.add(new RingkasanSesi(s.getId(), s.getMulai(), s.getSelesai(), s.getStatus(),
                        s.getModalAwal(), tunai, s.getPengeluaran(), s.getPenyesuaianVoid(),
                        s.getUangFisik(), s.getSelisih(), s.getCatatanSelisih()));
            }
            return hasil;
        } catch (SQLException e) {
            throw new DbException("Gagal membaca riwayat sesi kas", e);
        }
    }

    private long susutDalamRentang(LaporanDao dao, LocalDate dari, LocalDate sampai) {
        long total = 0;
        for (String detail : dao.detailOpname(dari.toString(), sampai.toString())) {
            Matcher m = NILAI_RUGI.matcher(detail == null ? "" : detail);
            if (m.find()) {
                total += Long.parseLong(m.group(1));
            }
        }
        return total;
    }

    private static void periksaRentang(LocalDate dari, LocalDate sampai) {
        if (dari == null || sampai == null) {
            throw new ServiceException("Rentang tanggal wajib diisi.");
        }
        if (sampai.isBefore(dari)) {
            throw new ServiceException("Tanggal akhir tidak boleh sebelum tanggal mulai.");
        }
    }
}
