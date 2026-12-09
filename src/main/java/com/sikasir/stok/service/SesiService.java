package com.sikasir.stok.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.function.Supplier;

import com.sikasir.stok.dao.AuditLogDao;
import com.sikasir.stok.dao.ProdukDao;
import com.sikasir.stok.dao.PenjualanDao;
import com.sikasir.stok.dao.SesiKasirDao;
import com.sikasir.stok.dao.UserDao;
import com.sikasir.stok.db.DbException;
import com.sikasir.stok.db.Koneksi;
import com.sikasir.stok.db.Tx;
import com.sikasir.stok.model.AuditLog;
import com.sikasir.stok.model.Penjualan;
import com.sikasir.stok.model.SesiKasir;
import com.sikasir.stok.model.User;
import com.sikasir.stok.util.TanggalWaktu;

/**
 * Sesi kas (satu laci bersama): buka / tutup / rekonsiliasi / void penjualan.
 *
 * <p>Aturan (PLAN F2.5, §3.4 #4 &amp; #5):
 * <ul>
 *   <li>Maksimal SATU sesi AKTIF (dijaga DB lewat unique index + cek service).</li>
 *   <li>Modal awal default = uang fisik sesi TUTUP terakhir; bila belum ada, 0.</li>
 *   <li>Penutupan memakai PIN Kasir (pemanggil harus berperan KASIR); selisih ≠ 0 wajib bercatatan.</li>
 *   <li>Void: PIN Pemilik + alasan wajib; hanya saat ada sesi AKTIF; stok kembali;
 *       void lintas sesi menambah {@code penyesuaian_void} sesi yang berjalan;
 *       nilai penjualan VOID selalu dikecualikan dari perhitungan tunai.</li>
 *   <li>Saldo seharusnya = modal + tunai jualan LUNAS − pengeluaran − penyesuaian void.</li>
 * </ul>
 */
public class SesiService {

    private final Supplier<Connection> bukaKoneksi;

    public SesiService() {
        this(Koneksi::buka);
    }

    /** Konstruktor paket-privat untuk pengujian. */
    SesiService(Supplier<Connection> bukaKoneksi) {
        this.bukaKoneksi = bukaKoneksi;
    }

    /** Ringkasan rekonsiliasi untuk pratinjau maupun hasil penutupan. Uang dalam sen. */
    public record RingkasanRekonsiliasi(long sesiId, long modalAwal, long tunaiPenjualan, long pengeluaran,
                                        long penyesuaianVoid, long saldoSeharusnya, long uangFisik,
                                        long selisih, boolean adaSelisih) {
    }

    /** Sesi AKTIF saat ini (untuk pratinjau layar Tutup Kasir). */
    public SesiKasir sesiAktif() {
        try (Connection koneksi = bukaKoneksi.get()) {
            return new SesiKasirDao(koneksi).sesiAktif().orElse(null);
        } catch (SQLException e) {
            throw new DbException("Gagal membaca sesi kas aktif", e);
        }
    }

    /** Nomor sesi berikutnya untuk judul tombol "Mulai Sesi #N" (foto L12). */
    public long nomorBerikutnya() {
        try (Connection koneksi = bukaKoneksi.get()) {
            return new SesiKasirDao(koneksi).nomorBerikutnya();
        } catch (SQLException e) {
            throw new DbException("Gagal menghitung nomor sesi berikutnya", e);
        }
    }

    /**
     * Modal awal yang disarankan: uang fisik sesi TUTUP terakhir (PLAN §3.4 butir 4).
     * Dialog Buka Sesi menampilkannya sebagai nilai awal yang boleh diubah.
     */
    public long modalAwalDisarankan() {
        try (Connection koneksi = bukaKoneksi.get()) {
            return new SesiKasirDao(koneksi).sesiTutupTerakhir()
                    .map(s -> s.getUangFisik() == null ? 0L : s.getUangFisik())
                    .orElse(0L);
        } catch (SQLException e) {
            throw new DbException("Gagal membaca modal awal sesi sebelumnya", e);
        }
    }

    /** Pratinjau rekonsiliasi tanpa menutup sesi. uangFisik boleh null (belum diisi). */
    public RingkasanRekonsiliasi pratinjau(Long uangFisik) {
        try (Connection k = bukaKoneksi.get()) {
            SesiKasir sesi = cariSesiAktif(k);
            return ringkas(k, sesi, uangFisik == null ? 0 : uangFisik, uangFisik == null);
        } catch (SQLException e) {
            throw new DbException("Gagal menghitung rekonsiliasi", e);
        }
    }

    public SesiKasir bukaSesi(long userId, Long modalAwal) {
        try (Connection k = bukaKoneksi.get()) {
            return Tx.jalan(k, kn -> {
                SesiKasirDao sesiDao = new SesiKasirDao(kn);
                UserDao userDao = new UserDao(kn);
                if (userDao.cariId(userId).filter(User::isAktif).isEmpty()) {
                    throw new ServiceException("Pengguna tidak ditemukan atau nonaktif.");
                }
                sesiDao.sesiAktif().ifPresent(s -> {
                    throw new ServiceException(
                            "Masih ada sesi kas AKTIF (#" + s.getId() + "). Tutup sesi terlebih dahulu.");
                });
                long modal;
                if (modalAwal != null) {
                    if (modalAwal < 0) {
                        throw new ServiceException("Modal awal tidak boleh negatif.");
                    }
                    modal = modalAwal;
                } else {
                    modal = sesiDao.sesiTutupTerakhir().map(SesiKasir::getUangFisik).orElse(0L);
                }
                SesiKasir sesi = new SesiKasir();
                sesi.setDibukaOlehUserId(userId);
                sesi.setMulai(TanggalWaktu.sekarang());
                sesi.setModalAwal(modal);
                long id = sesiDao.buka(sesi);
                return sesiDao.cariId(id).orElseThrow();
            });
        } catch (SQLException e) {
            throw new DbException("Gagal membuka koneksi transaksi sesi kas", e);
        }
    }

    /** Catat pengeluaran laci (petty cash) pada sesi AKTIF. */
    public void catatPengeluaran(long sen, String catatan) {
        if (sen <= 0) {
            throw new ServiceException("Nominal pengeluaran harus lebih dari 0.");
        }
        try (Connection k = bukaKoneksi.get()) {
            SesiKasir sesi = cariSesiAktif(k);
            if (!new SesiKasirDao(k).tambahPengeluaran(sesi.getId(), sen, wajar(catatan))) {
                throw new ServiceException("Sesi kas tidak aktif; pengeluaran gagal dicatat.");
            }
        } catch (SQLException e) {
            throw new DbException("Gagal mencatat pengeluaran sesi", e);
        }
    }

    /** Tutup sesi AKTIF. Membutuhkan PIN milik pemanggil yang berperan KASIR. */
    public RingkasanRekonsiliasi tutupSesi(long userId, char[] pin, long uangFisik, String catatanSelisih) {
        if (uangFisik < 0) {
            throw new ServiceException("Uang fisik tidak boleh negatif.");
        }
        try (Connection k = bukaKoneksi.get()) {
            return Tx.jalan(k, kn -> {
                User pemanggil = new UserDao(kn).cariId(userId)
                        .orElseThrow(() -> new ServiceException("Pengguna tidak ditemukan."));
                if (!pemanggil.isAktif() || !"KASIR".equals(pemanggil.getRole())) {
                    throw new ServiceException("Penutupan sesi membutuhkan PIN Kasir.");
                }
                if (!new AuthService(new UserDao(kn), new AuditLogDao(kn)).verifikasiPin(userId, pin)) {
                    throw new ServiceException("PIN Kasir salah.");
                }

                SesiKasir sesi = cariSesiAktif(kn);
                RingkasanRekonsiliasi r = ringkas(kn, sesi, uangFisik, false);
                String catatan = wajar(catatanSelisih);
                if (r.selisih() != 0 && catatan == null) {
                    throw new ServiceException("Ada selisih kas. Catatan selisih wajib diisi.");
                }
                boolean ok = new SesiKasirDao(kn).tutup(sesi.getId(), uangFisik, r.selisih(),
                        catatan, userId, TanggalWaktu.sekarang());
                if (!ok) {
                    throw new ServiceException("Sesi kas sudah ditutup atau tidak ditemukan.");
                }
                return r;
            });
        } catch (SQLException e) {
            throw new DbException("Gagal menutup sesi kas", e);
        }
    }

    /**
     * Void transaksi penjualan. Hanya PEMILIK (PIN Pemilik + alasan wajib) dan hanya
     * saat ada sesi AKTIF. Stok dikembalikan; void lintas sesi menambah penyesuaian
     * pada sesi yang sedang berjalan; transaksi VOID tidak dihitung di rekonsiliasi.
     */
    public void voidPenjualan(long penjualanId, long pemanggilId, char[] pin, String alasan) {
        String alasanBersih = wajar(alasan);
        if (alasanBersih == null) {
            throw new ServiceException("Alasan void wajib diisi.");
        }
        try (Connection k = bukaKoneksi.get()) {
            Tx.jalan(k, kn -> {
                UserDao userDao = new UserDao(kn);
                User pemanggil = userDao.cariId(pemanggilId)
                        .orElseThrow(() -> new ServiceException("Pengguna tidak ditemukan."));
                if (!pemanggil.isAktif() || !"PEMILIK".equals(pemanggil.getRole())) {
                    throw new ServiceException("Void hanya bisa dilakukan oleh PEMILIK.");
                }
                if (!new AuthService(userDao, new AuditLogDao(kn)).verifikasiPin(pemanggilId, pin)) {
                    throw new ServiceException("PIN Pemilik salah.");
                }

                SesiKasir sesiAktif = new SesiKasirDao(kn).sesiAktif().orElseThrow(() ->
                        new ServiceException("Void ditolak: buka sesi kas terlebih dahulu di Tutup Kasir"));

                PenjualanDao penjualanDao = new PenjualanDao(kn);
                Penjualan penjualan = penjualanDao.cariId(penjualanId)
                        .orElseThrow(() -> new ServiceException("Transaksi #" + penjualanId + " tidak ditemukan."));
                if ("VOID".equals(penjualan.getStatus())) {
                    throw new ServiceException("Transaksi #" + penjualanId + " sudah di-void.");
                }

                ProdukDao produkDao = new ProdukDao(kn);
                var detail = penjualanDao.detailUntuk(penjualanId);
                for (var d : detail) {
                    produkDao.tambahStok(d.getProdukId(), d.getQtyPcs());
                }

                boolean lintasSesi = penjualan.getSesiId() != sesiAktif.getId();
                if (lintasSesi
                        && !new SesiKasirDao(kn).tambahPenyesuaianVoid(sesiAktif.getId(), penjualan.getTotal())) {
                    throw new ServiceException("Gagal memperbarui penyesuaian void sesi aktif.");
                }
                if (!penjualanDao.setVoid(penjualanId, pemanggilId, alasanBersih, TanggalWaktu.sekarang())) {
                    throw new ServiceException("Transaksi #" + penjualanId + " sudah di-void.");
                }

                AuditLog log = new AuditLog();
                log.setWaktu(TanggalWaktu.sekarang());
                log.setUserId(pemanggilId);
                log.setAksi("VOID_PENJUALAN");
                log.setEntitas("penjualan");
                log.setEntitasId(penjualanId);
                log.setDetail("{\"total\":" + penjualan.getTotal()
                        + ",\"alasan\":\"" + escJson(alasanBersih) + "\""
                        + ",\"lintas_sesi\":" + lintasSesi
                        + ",\"jumlah_item\":" + detail.size() + "}");
                new AuditLogDao(kn).insert(log);
                return null;
            });
        } catch (SQLException e) {
            throw new DbException("Gagal memproses void", e);
        }
    }

    /** Total tunai LUNAS + rumus saldo seharusnya untuk sebuah sesi. */
    private RingkasanRekonsiliasi ringkas(Connection k, SesiKasir sesi, long uangFisik, boolean tanpaFisik) {
        long tunai = new PenjualanDao(k).perSesi(sesi.getId()).stream()
                .filter(p -> "LUNAS".equals(p.getStatus()))
                .mapToLong(Penjualan::getTotal)
                .sum();
        long saldo = sesi.getModalAwal() + tunai - sesi.getPengeluaran() - sesi.getPenyesuaianVoid();
        long selisih = uangFisik - saldo;
        // pratinjau tanpa uang fisik: selisih dianggap 0 dan tidak ditandai ada selisih
        if (tanpaFisik) {
            selisih = 0;
        }
        return new RingkasanRekonsiliasi(sesi.getId(), sesi.getModalAwal(), tunai, sesi.getPengeluaran(),
                sesi.getPenyesuaianVoid(), saldo, tanpaFisik ? 0 : uangFisik, selisih, !tanpaFisik && selisih != 0);
    }

    private SesiKasir cariSesiAktif(Connection k) {
        return new SesiKasirDao(k).sesiAktif()
                .orElseThrow(() -> new ServiceException("Tidak ada sesi kas AKTIF. Buka sesi kas terlebih dahulu."));
    }

    private static String wajar(String teks) {
        if (teks == null) {
            return null;
        }
        String bersih = teks.trim();
        return bersih.isEmpty() ? null : bersih;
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
