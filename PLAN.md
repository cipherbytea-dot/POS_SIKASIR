# PLAN.md - Rencana Produk & Teknis SIKASIR-STOK (DINAMIS)

**Status dokumen:** DINAMIS - dibaca dan diperbarui secara berkala untuk menjaga kontinuitas konteks (aturan pembaruan: §3.8). Aturan tetap proses & batasan hanya di `AGENTS.md` (root).
**Status proyek:** SELESAI — Fase 1 (Fondasi & Database) 2026-12-04, Fase 2 (Service & Aturan Bisnis) + Fase 3 (Verifikasi Backend) 2026-12-05, Fase 4 (UI + Packaging) 2026-12-09. **145 unit test hijau**, `mvn clean package` sukses, paket `sikasir-stok_1.0.0_amd64.deb` terbentuk dan teruji berjalan offline (rincian bukti: §3.9).
**Referensi UI absolut:** **14 foto acuan di `ui-referensi/` (root proyek)**, nama berkas persis - mutlak untuk tampilan, label, susunan menu, fitur, dan data demo. Bila teks PLAN.md bertentangan dengan foto: FOTO yang menang, dokumen disesuaikan pada commit yang sama.

---

## 1. Deskripsi Proyek

- **Tujuan:** aplikasi desktop offline-first untuk **Kantin Masjid Baiturrahman** (kantin umum di pinggir jalan raya utama; pembeli anonim seperti musafir dan warga lewat; transaksi tunai cepat nominal receh; kunjungan membludak saat waktu salat/Jumat; barang dijual 100% ritel kemasan; kulakan lewat agen grosir per dus/karton dengan harga naik-turun).
- **Fungsi utama:** (1) POS kasir tunai dengan grid produk besar dan keranjang cepat; (2) pencatatan pembelian/kulakan per dus dengan konversi dus→pcs dan HPP moving average otomatis; (3) manajemen stok: master data, stock opname, peringatan menipis/habis/kedaluwarsa; (4) sesi kas harian dan rekonsiliasi laci (saldo seharusnya vs uang fisik); (5) laporan pemilik: Laba/Rugi, Rekap Pembelian, Stok & Kedaluwarsa, Rekonsiliasi Kas, export CSV; (6) audit trail append-only dan void ber-PIN; (7) backup satu file dan seeder data demo.
- **Bentuk & batasan:** desktop single-terminal, satu file SQLite `data/sikasir.db`, tanpa server/internet/sinkronisasi - internet mati pun kasir tetap bisa jualan; backup = menyalin satu file; versi aplikasi 1.0.0 (footer login + kartu Info Aplikasi).
- **Peran & akses (model = foto):** KASIR - sidebar "**MENU KASIR**": Dashboard, POS Kasir, Master Data, Pembelian, Stok Opname, Tutup Kasir. OWNER (PEMILIK) - sidebar "**MENU OWNER**": Dashboard, Laporan, Pengaturan. Guard PIN: **void = PIN Pemilik + alasan wajib**; **penutupan sesi = PIN Kasir**; sesi TUTUP beku; transaksi yang sudah selesai tidak pernah bisa diedit/dihapus.
- **Syarat minimal aplikasi (rubrik tetap - WAJIB):** (1) Login 2 peran, kata sandi di-hash PBKDF2 (Kasir = PIN 6 digit; Owner (Pemilik) = password + PIN konfirmasi); (2) 3 modul master CRUD + cari (Produk, Supplier, Pengguna; + Kategori); (3) modul transaksi commit/rollback (POS Kasir; Pembelian modul kedua); (4) Model-DAO-View + PreparedStatement 100% query. Pemetaan milestone dan validasi penuh: §3.1.
- **Urutan pengerjaan:** BACKEND DULU (Fase 1-3), UI PALING AKHIR (Fase 4). Alasannya konkret: seluruh aturan bisnis dan database harus beres dan teruji lewat unit test sebelum ada satu pun layar; UI hanyalah kulit yang memanggil service - cara ini menjaga kontinuitas konteks (backend terverifikasi tidak berubah lagi saat UI dibangun).

## 2. Arsitektur Modul

| Modul (paket) | Tanggung jawab utama (satu baris) |
|---|---|
| `db.Koneksi` | Satu-satunya pembuka koneksi SQLite; wajib menjalankan `PRAGMA foreign_keys = ON` + `PRAGMA busy_timeout = 5000`. |
| `db.Skema` | Bootstrap DDL 8 tabel inti + `sesi_kasir` + `audit_log` dari `skema.sql`; seed akun hanya saat database BARU. |
| `db.Tx` | Template transaksi JDBC (`Tx.run`): `autoCommit = false` → kerja → commit, atau rollback total bila gagal. |
| `model` | POJO murni tanpa logika: User, Kategori, Produk, Supplier, Pembelian(+Detail), Penjualan(+Detail), SesiKasir, AuditLog, dan row laporan. |
| `dao` | Satu-satunya tempat SQL CRUD, 100% PreparedStatement: 8 DAO (User, Kategori, Produk, Supplier, Pembelian, Penjualan, SesiKasir, AuditLog) + ResultSet→POJO. |
| `service` | Seluruh aturan bisnis & orkestrasi transaksi: Auth, Master, Pembelian (dus→pcs + HPP), Penjualan (POS atomik), Sesi (buka/tutup/void/rekonsiliasi), Opname, Laporan, Backup, Seeder. |
| `ui` | Seluruh Swing (shell, login, 12 layar, struk, dialog, toast) mengikuti foto `ui-referensi/`; DIBANGUN TERAKHIR (Fase 4). |
| `util` | FormatUang (sen↔rupiah id-ID), HashUtil (PBKDF2), tanggal/waktu, export CSV UTF-8 BOM. |

- **Arah ketergantungan satu arah:** `ui` → `service` → `dao` → `db`; `model` dipakai semua; UI tidak pernah memanggil DAO langsung; DAO tanpa aturan bisnis; aturan teknis lengkap di AGENTS.md §3.2.

## 3. Rencana Teknis

> Bagian ini adalah dokumen teknis hidup: **dibaca ulang seluruhnya (terutama §3.1-§3.4) di awal setiap sesi kerja** sebelum menyentuh kode, dan **diperbarui setiap kali desain berubah** (aturan lengkap §3.8).

### 3.1 Urutan Fase & Status Milestone (murni dari nol - backend dulu, UI terakhir)

| Item | Isi ringkas | Status | Tanggal Penyelesaian |
|---|---|---|---|
| **Fase 1 - Fondasi & Database (backend)** | Repo, skema 8+2 tabel, koneksi + PRAGMA, model + DAO dasar | ✅ Selesai | 2026-12-04 |
| F1.0 - Scaffold & Repo | Maven + 5 plugin terkunci, struktur paket, .gitignore, README kerangka, folder `ui-referensi/` tersedia, arsipkan berkas .md lama ke `docs/arsip/` | ✅ Selesai | 2026-12-04 |
| F1.1 - Skema & Bootstrap DB | `skema.sql` (8 tabel inti + `sesi_kasir` + `audit_log`), bootstrap otomatis saat DB baru, seed akun PBKDF2 | ✅ Selesai | 2026-12-04 |
| F1.2 - Model + DAO Dasar + util | POJO seluruh entitas, `Koneksi` (2 PRAGMA), `Tx`, 8 DAO (insert/find/update dasar), FormatUang + HashUtil | ✅ Selesai | 2026-12-04 |
| **Fase 2 - Service & Aturan Bisnis (backend)** | Seluruh logika bisnis + unit test patokan | ✅ Selesai | 2026-12-05 |
| F2.1 - AuthService | PBKDF2 + salt unik, verifikasi konstant-time, lockout 5×30 detik in-memory, ganti sandi/reset PIN | ✅ Selesai | 2026-12-04 |
| F2.2 - MasterService | CRUD + cari Produk/Supplier/Kategori/Pengguna; validasi (nama unik, harga > 0, rasio ≥ 1); `aktif = 0`; escape wildcard LIKE (§3.4 #11); username lowercase; reset PIN khusus PEMILIK; audit `EDIT_MASTER` | ✅ Selesai | 2026-12-05 |
| F2.3 - PembelianService | Nota atomik, konversi Dus→Pcs, harga per pcs HALF_UP (sen), HPP moving average, snapshot `rasio_terpakai` | ✅ Selesai | 2026-12-05 |
| F2.4 - PenjualanService | POS atomik, anti-minus, snapshot harga jual & HPP, wajib sesi AKTIF, hitung kembalian | ✅ Selesai | 2026-12-05 |
| F2.5 - SesiService | Satu sesi AKTIF, buka (modal default = uang fisik sesi sebelumnya), tutup (PIN Kasir), rekonsiliasi + `catatan_selisih`, `penyesuaian_void`, void (PIN Pemilik + alasan) & void lintas sesi tanpa hitung ganda | ✅ Selesai | 2026-12-05 |
| F2.6 - OpnameService | Kerugian = nilai mutlak selisih × HPP selalu positif, surplus audit-only, audit log STOCK_OPNAME | ✅ Selesai | 2026-12-05 |
| F2.7 - Laporan + Backup + Seeder | Laba dari snapshot (VOID dikecualikan), tren 7 hari, per kategori, Rekap Pembelian, Stok & Kedaluwarsa, riwayat rekonsiliasi, CSV UTF-8 BOM; backup `sikasir-YYYYMMDD.db`; seeder data demo §3.6 (idempoten, manual; nomor struk/nota foto tidak direproduksi persis — lihat catatan di kode) | ✅ Selesai | 2026-12-05 |
| **Fase 3 - Verifikasi Backend (backend, headless)** | Seluruh backend & database beres dan teruji - prasyarat UI | ✅ Selesai | 2026-12-05 |
| F3.1 - Audit Kualitas Backend | Cek lint AGENTS §2.4 kosong, PreparedStatement 100%, test rollback + FK yatim, ambang coverage AGENTS §6.2 (9/9 service, 13/13 dao tercakup test — termasuk LaporanDaoTest & SqlsTest yang baru) | ✅ Selesai | 2026-12-05 |
| F3.2 - Uji End-to-End Headless | Skenario satu hari operasional penuh lewat service (buka sesi → beli → jual → void → opname → tutup → laporan) sebagai integrasi test (`AlurOperasionalTest`) | ✅ Selesai | 2026-12-05 |
| **Fase 4 - UI (terakhir) + Packaging** | Seluruh layar Swing mengikuti foto `ui-referensi/` | ✅ Selesai | 2026-12-09 |
| F4.1 - Shell & Login (L01) | Jendela utama CardLayout, sidebar per peran, kartu login persis foto, status printer nyata | ✅ Selesai | 2026-12-05 |
| F4.2 - Layar Kasir | POS (L03), Dashboard kasir (L02), Master Data (L04), Pembelian (L05), Stok Opname & Audit Log (L06), Tutup Kasir (L07) | ✅ Selesai | 2026-12-08 |
| F4.3 - Layar Pemilik | Dashboard pemilik Laba/Rugi (L08), Laporan 3 tab (L09), Pengaturan (L10), Struk (L11), interaksi kecil (L12) | ✅ Selesai | 2026-12-09 |
| F4.4 - Penyempurnaan Rubrik & Elemen Belum Terdefinisi | Panel Supplier & Kategori CRUD+cari + kolom cari pengguna (rubrik #2 penuh); tujuan kartu "Riwayat Shift" (K1); perilaku "Bantuan akses" (K2) | ✅ Selesai | 2026-12-09 |
| F4.5 - Packaging & Verifikasi Akhir | `jpackage` `.deb`, uji offline penuh, snapshot eksekusi, checklist rubrik 4 syarat penuh | ✅ Selesai | 2026-12-09 |

> Seluruh milestone F1.0-F4.5 selesai. Prasyarat Fase 4: seluruh DoD Fase 1-3 terpenuhi (backend & database beres dan teruji). Pemetaan rubrik: #1 → F2.1 + F4.1; #2 → F2.2 + F4.4; #3 → F2.3-F2.5 (diuji F3.2); #4 → sejak F1.2, diaudit F3.1; validasi penuh di F4.5 (§3.9).

**DoD per fase (syarat lanjut ke fase berikutnya):**
- **Fase 1:** DB terbentuk dari nol saat run pertama; dua PRAGMA aktif (uji FK yatim ditolak); seluruh POJO + DAO teruji JUnit.
- **Fase 2:** seluruh unit test patokan §3.3 hijau; setiap service & DAO punya test; rollback dan anti-minus teruji.
- **Fase 3:** cek lint AGENTS §2.4 kosong; integrasi test skenario harian hijau; API service siap dipakai UI → **prasyarat Fase 4 terpenuhi**.
- **Fase 4:** seluruh layar meniru foto; `.deb` terpasang dan berjalan offline; checklist rubrik 4 syarat penuh; snapshot eksekusi disimpan.

### 3.2 Skema Database (SQLite - 8 tabel inti + 2 pelengkap)

Prinsip: PK `INTEGER AUTOINCREMENT`; FK `ON DELETE RESTRICT` (efektif hanya dengan dua PRAGMA wajib per koneksi); seluruh uang integer sen (tanpa kolom REAL) dengan `CHECK (… >= 0)` pada seluruh kolom uang (`selisih` sengaja TANPA CHECK karena boleh negatif); master berhistori dinonaktifkan `aktif = 0`, bukan dihapus; waktu `TEXT` ISO-8601; tanggal murni `YYYY-MM-DD`; nomor struk `#TRX-0001` (zero-pad 4 digit); nomor nota pembelian = nomor fisik grosir (teks, wajib). Satu laci bersama: dijaga DB lewat **unique partial index** `idx_sesi_kasir_satu_aktif` pada `sesi_kasir(status) WHERE status = 'AKTIF'` — maksimal satu sesi AKTIF sekalipun guard service ditembus.

**Relasi:** `kategori_produk 1─N produk`; `supplier 1─N pembelian 1─N pembelian_detail N─1 produk`; `users 1─N penjualan 1─N penjualan_detail N─1 produk`; `users 1─N pembelian (pencatat)`; `penjualan.sesi_id N─1 sesi_kasir`.

| Tabel | Kolom kunci |
|---|---|
| `users` | id, username (UNIQUE), nama_lengkap, role (`KASIR`/`PEMILIK`), password_hash (wajib PEMILIK), pin_hash (wajib KASIR 6 digit; pemilik juga memuat PIN konfirmasi aksi sensitif - foto "Password + PIN (PBKDF2)"), aktif, dibuat_pada |
| `kategori_produk` | id, nama (UNIQUE), warna_hex (dot kartu POS), urutan, aktif |
| `produk` | id, nama, kategori_id FK, harga_jual (sen), stok_pcs (satu-satunya sumber stok), rasio_konversi (pcs per dus; NULL bila tak dijual per dus), hpp_terkini (sen), stok_minimum (default 10), tanggal_expired (NULL, diisi MANUAL), barcode (opsional), aktif |
| `supplier` | id, nama, kontak_telepon, alamat, catatan, aktif |
| `pembelian` | id, supplier_id FK, user_id FK, tanggal `YYYY-MM-DD`, nomor_nota, metode_bayar (default `TUNAI`), total_bayar (sen), catatan |
| `pembelian_detail` | id, pembelian_id FK, produk_id FK, satuan (`DUS`/`PCS`), qty_dus, rasio_terpakai (snapshot), qty_pcs, harga_beli_per_dus (NULL), harga_beli_per_pcs (sen = harga dus ÷ rasio, HALF_UP), diskon (0), subtotal (sen) |
| `penjualan` | id, user_id FK (kasir), sesi_id FK → `sesi_kasir`, waktu, total, bayar_tunai, kembalian (sen), metode_bayar, status (`LUNAS`/`VOID`), void_oleh_user_id, void_alasan, void_pada |
| `penjualan_detail` | id, penjualan_id FK, produk_id FK, nama_produk_snapshot, qty_pcs, harga_jual_satuan (sen), subtotal (sen), hpp_satuan_snapshot (sen) |
| `sesi_kasir` | id, dibuka_oleh_user_id, mulai, selesai (NULL saat AKTIF), modal_awal, pengeluaran (default 0), pengeluaran_catatan, penyesuaian_void (sen, default 0), uang_fisik (NULL), selisih (NULL), catatan_selisih (wajib bila selisih ≠ 0), ditutup_oleh_user_id, status (`AKTIF`/`TUTUP`) |
| `audit_log` | id, waktu, user_id, aksi (`LOGIN_GAGAL`, `VOID_PENJUALAN`, `STOCK_OPNAME`, `EDIT_MASTER`, `BACKUP`), entitas, entitas_id, detail (JSON; STOCK_OPNAME wajib memuat stok_sistem, stok_fisik, selisih_pcs, hpp_sen_saat_opname, nilai_kerugian_sen); append-only (dilarang UPDATE/DELETE) |

**Indeks wajib:** `penjualan(waktu)`, `penjualan_detail(penjualan_id)`, `penjualan_detail(produk_id)`, `pembelian(tanggal)`, `pembelian_detail(pembelian_id)`, `produk(kategori_id)`, `sesi_kasir(status)`.

**Patokan rekonsiliasi (foto):** modal 300.000 + tunai 1.045.000 - pengeluaran 45.000 = saldo seharusnya **1.300.000**; fisik 1.288.000 → selisih **kurang Rp 12.000** → `catatan_selisih` wajib.

### 3.3 Rencana Backend & Test Patokan

- **Kebijakan transaksi `Tx.run`:** POS = insert `penjualan` → `penjualan_detail` (snapshot harga & HPP sen) → update stok (guard `stok >= qty` sebelum commit) → commit; Pembelian = insert `pembelian` → `pembelian_detail` (snapshot rasio & harga per pcs sen) → stok bertambah → HPP moving average → commit; Void = update `penjualan` → kembalikan stok → audit → (lintas sesi: `penyesuaian_void`) → commit; Tutup = update `sesi_kasir` + audit → commit; Opname = update stok + audit → commit. Kegagalan di tengah = rollback total, tanpa baris yatim.
- **Inventaris DAO (8):** UserDao (findByUsername, findAll+cari, insert, gantiSandi, resetPin, setAktif), KategoriDao, ProdukDao (filter kategori + cari + paging, tambahStok/kurangiStok atomik + guard, updateHpp), SupplierDao, PembelianDao (insertNota transaksional), PenjualanDao (insertTransaksi transaksional, listHariIni, listPerSesi, setVoid), SesiKasirDao (getSesiAktif, buka, tutup, listRiwayat), AuditLogDao (insert append-only, listTerbaru).
- **Inventaris service (9):** Auth, Master, Pembelian, Penjualan, Sesi, Opname, Laporan, Backup, Seeder - tanggung jawab satu baris masing-masing ada di §2.
- **API baca khusus layar (F4.2-F4.3, read-only):** `ProdukDao.cariAktif/hitungAktif`, `MasterService.cariProdukAktif/hitungProdukAktif`, `PenjualanService.riwayatSesi/nomorBerikutnya/struk`, `PenjualanDao.namaKasir`, `SesiService.sesiAktif/nomorBerikutnya/modalAwalDisarankan`, `SesiKasirDao.nomorBerikutnya`, `LaporanService.ringkasanInventaris/jejakAudit/labaRugi/omzetHarian/labaPerKategori/rekapPembelian/stokKedaluwarsa/riwayatRekonsiliasi` - dipakai UI F4.2-F4.3 dan diuji unit; tidak mengubah aturan bisnis.
- **Aturan SQL:** 100% PreparedStatement (dilarang concat / String.format SQL); query CRUD hanya di `dao`; DDL dari satu berkas `skema.sql`; dua PRAGMA hanya di `Koneksi` (satu tempat).
- **Unit test patokan (angka):** HPP stok 12 @ 2.400 + 72 @ 2.500 → **248571 sen**; pembelian 95.000 ÷ rasio 24 → **395833 sen/pcs**, subtotal baris DUS tetap **285.000**; rekonsiliasi **1.300.000** & selisih kurang **12.000**; kerugian opname 3 pcs × 2.500 → **750.000 sen (positif)**; kembalian #TRX-0048 = **27.000**; lockout 5 kali gagal → kunci 30 detik.

### 3.4 Aturan Bisnis Terapan

1. **Uang = sen integer; pembulatan tunggal** (detail AGENTS §3.3). Subtotal baris **DUS** = `qty_dus × harga_beli_per_dus − diskon` (diskon sen 0, identik nota fisik); baris **PCS** = `qty_pcs × harga_beli_per_pcs − diskon`; `total_bayar` = Σ subtotal tanpa pembulatan ulang.
2. **HPP Moving Average WAJIB:** `HPP_baru = (stok_lama × HPP_lama + qty_beli_pcs × harga_beli_per_pcs) ÷ (stok_lama + qty_beli_pcs)` - dihitung ulang setiap pembelian; pembagian dalam rupiah `BigDecimal` scale 2 HALF_UP lalu × 100 menjadi sen. Penjualan meng-snapshot HPP saat itu ke `penjualan_detail`; laba historis tidak berubah saat HPP bergeser. FIFO/LIFO/harga terakhir: HARAM.
3. **Konversi Dus → Pcs:** stok satu satuan pcs; pembelian DUS menambah `qty_dus × rasio`; `rasio_terpakai` di-snapshot per baris; mengubah rasio produk tidak mengubah histori pembelian.
4. **Sesi kas (satu laci bersama):** maksimal SATU sesi AKTIF per terminal; dibuka lewat dialog "Buka Sesi Kas Baru" oleh pengguna yang bertransaksi pertama (kasir maupun pemilik); default modal awal = uang fisik sesi sebelumnya (foto: 1.288.000 → "Mulai Sesi #13"); setiap penjualan menyimpan `sesi_id`; penutupan memakai PIN Kasir; sesi TUTUP beku (uang fisik, selisih, dan totalnya tidak pernah dihitung ulang).
5. **Void (PEMILIK):** PIN Pemilik + alasan wajib; status → `VOID` (bukan delete), stok kembali, keluar dari tunai rekonsiliasi, tetap tampil "Void" di aktivitas, wajib audit; hanya bila ada sesi AKTIF (ditolak dengan pesan manusiawi: "Void ditolak: buka sesi kas terlebih dahulu di Tutup Kasir"); void pada sesi berjalan TANPA menambah `penyesuaian_void`; void lintas sesi → nilai tunai masuk `penyesuaian_void` sesi AKTIF yang berjalan; transaksi VOID selalu dikecualikan dari laba/rugi.
6. **Stock Opname:** `nilai_kerugian_sen = |selisih_pcs| × hpp_sen_saat_opname` **SELALU POSITIF** (foto: 3 × 2.486 = Rp 7.458; 5 × 6.800 = Rp 34.000); selisih 0/positif → kerugian 0, surplus hanya di audit log; sumber baris "Kerugian Susut/Rusak" → "Laba Setelah Susut" (= Laba Kotor - Kerugian; foto: 4.037.500 = 4.075.000 - 37.500).
7. **Kedaluwarsa:** `tanggal_expired` diisi & diperbarui **MANUAL** oleh pengguna (banner foto: "Pembelian tidak mengubah tanggal kedaluwarsa"); peringatan indikatif bukan per batch (tanpa tabel batch); Dashboard ambang ≤ 7 hari; blok laporan Stok & Kedaluwarsa ≤ 14 hari.
8. **Export & cetak:** CSV **UTF-8 dengan BOM, pemisah titik koma `;`, angka tanpa pemisah ribuan, desimal koma** (terbuka normal di LibreOffice id-ID; toast foto: "Export CSV berhasil (UTF-8 BOM, pemisah titik koma)"); Cetak PDF via dialog sistem; grafik `Graphics2D` panel kustom tanpa library chart.
9. **Backup:** salin satu file DB ke `backup/sikasir-YYYYMMDD.db` (foto: `sikasir-20261201.db`); aksi BACKUP masuk audit log ("Disimpan ke backup/sikasir-20261201.db"); prosedur restore di README.
10. **Alur data ringkas:** Pembelian (nota → detail + snapshot → stok naik + HPP geser) → POS (klik → keranjang → BAYAR atomik → stok turun → tunai masuk sesi AKTIF) → Tutup Kasir (saldo seharusnya → uang fisik → selisih → catatan → beku) → Laporan (laba dari snapshot; VOID dikecualikan; susut dari audit opname; peringatan mengalir ke Dashboard & badge POS).
11. **Escape wildcard pencarian (utang teknis terjadwal):** parameter pencarian (`cari`) memakai `LIKE '%kata%'` dengan parameter bound (aman dari SQL injection), tetapi wildcard `%`/`_` dari input pengguna ikut ditafsirkan sebagai pola — bukan celah keamanan, hanya hasil cari bisa melebar. **Keputusan:** escape wildcard (`ESCAPE '\'` + `Sqls.polaCari`) diimplementasikan di F2.2 pada seluruh query `LIKE` DAO (Produk/Supplier/Kategori/User). F4 tinggal memakai jalur service yang sudah aman.
12. **Verifikasi PIN aksi sensitif TANPA lockout (keputusan pemilik repo, 2026-12-04):** `AuthService.verifikasiPin` (void/tutup sesi) tidak memakai lockout — sengaja sederhana untuk aplikasi internal kantin; lockout 5×30 detik HANYA berlaku di login. Diterima sadar, jangan "diperbaiki" tanpa persetujuan.
13. **Username dinormalkan lowercase** (keputusan pemilik repo, 2026-12-04): input login di-trim + lowercase sebelum dicari; MasterService (F2.2) WAJIB menyimpan `username` lowercase saat membuat/mengubah user, agar konsisten.
14. **`AuthService.resetPin` hanya setelah otorisasi peran:** pemanggil (F2.2 MasterService / UI Kelola Pengguna) WAJIB memverifikasi pemanggil berperan PEMILIK sebelum memanggil `resetPin`; `resetPin` sendiri tidak memeriksa peran. Ditegakkan dan diuji di F2.2.

### 3.5 Spesifikasi UI (Fase 4 - dibangun terakhir; acuan = foto `ui-referensi/`)

14 foto acuan (nama berkas persis di `ui-referensi/`):

| Foto | Layar | Catatan acuan utama |
|---|---|---|
| `Login.png` | L01 Login | kartu tengah di latar grid, segmented **Kasir / Owner (Pemilik)**, footer v1.0.0 + status printer nyata |
| `Dashboard.png` | L02 Dashboard Kasir | 4 KPI + **6 kartu menu (termasuk Riwayat Shift)** + Aktivitas Terbaru + Peringatan |
| `POS Kasir.png` | L03 POS Kasir | 70/30, kartu produk 176 px, keranjang #TRX-0048, quick cash, Kembalian hijau |
| `Inventaris Data.png` | L04 Master Data | 4 KPI inventaris, filter chip, kolom **HPP Terkini**, paginasi 8/halaman |
| `Pembelian.png` | L05 Pembelian | form nota, satuan **Dus - N pcs**, banner "Pembelian tidak mengubah tanggal kedaluwarsa" |
| `Stok Opname.png` | L06 Stok Opname & Audit Log | badge kerugian live (nilai mutlak selisih × HPP) + **Riwayat Audit Log (Append-Only)** |
| `Rekonsiliasi Kas Harian.png` | L07 Tutup Kasir | **tanpa sidebar**, Ringkasan Sistem + numpad, footer "Penutupan membutuhkan PIN Kasir" |
| `Dashboard Owner.png` | L08 Dashboard Pemilik | **Laba/Rugi penuh**: 4 KPI + Kerugian Susut + Laba Setelah Susut + Tren Omzet + Rekap per Kategori |
| `Laporan Rekonsoilasi.png` | L09 tab Rekonsiliasi Kas | riwayat sesi (AKTIF/TUTUP) + KPI akumulasi |
| `Laporan Stok & Kedaluwarsa.png` | L09 tab Stok & Kedaluwarsa | KPI valuasi + tabel kedaluwarsa (blok ≤ 14 hari) |
| `Rekap Pembelian.png` | L09 tab Rekap Pembelian | KPI stok masuk + tabel nota per supplier |
| `Pengaturan.png` | L10 Pengaturan | Kelola Pengguna (**PBKDF2**), Printer Sistem, Backup & Seeder Demo, Info Aplikasi (sen integer) |
| `Struk.png` | L11 Struk | **KANTIN MASJID BAITURRAHMAN**, Jl. Raya Kadugede Kab. Kuningan, barcode #TRX |
| `Interaksi Kecil.png` | L12 Interaksi Kecil | dropdown satuan, popover aksi baris, dialog Buka Sesi/Void (PIN Pemilik), toast |

- **Design token:** accent `#1B61C9` (hover `#254FAD`, soft 10%); latar `#F1F3F6`; surface `#FFFFFF`/`#F8FAFC`; border `#E0E2E6`; teks `#181D26` (muted 62%); success `#006400`, warn kuning, danger `#DC2626` (soft 9%); radius 12/16/24 px; grid 8 px; ikon outline 24 px satu keluarga; font Noto Sans/fallback sistem; angka uang rata kanan tebal format id-ID.
- **Proporsi kunci:** jendela minimal 1280×800 default maximized; sidebar 15% + konten 77% (Tutup Kasir tanpa sidebar); POS 70/30 dengan grid 4 kolom; kartu produk ±308×176 px; field/sidebar item tinggi 56 px; tombol BAYAR / SELESAI 72 px; numpad 88 px; banner hasil ±74 px; fokus ring 3 px.
- **Komponen reusable:** `TileProdukButton`, `ChipKategori`, `KartuKPI`, `PanelShell`, `NumpadPanel`, `DialogStruk`, `DialogVoidPIN`, `DialogPINKonfirmasi`, `DialogBukaSesi`, `BarisPopoverAksi`.
- **Detail layar:** setiap layar dibangun meniru fotonya; angka pada foto = target tampilan seeder (§3.6); status selalu ikon + teks (tidak pernah warna saja); pesan selalu manusiawi berbahasa Indonesia; label layar = persis foto.
- **Elemen belum terdefinisi di foto (keputusan K1-K2, selesai F4.4):** kartu "Riwayat Shift" membuka `DialogRiwayatShift` (ringkasan sesi terminal berjalan + daftar struk sesi AKTIF, klik dua kali membuka struk); link "Bantuan akses" menampilkan dialog kontak Owner (Pemilik) aktif dan menegaskan reset kredensial hanya lewat Pengaturan → Kelola Pengguna. Panel CRUD Supplier & Kategori dijangkau dari dua tombol baru pada baris aksi Master Data dan memakai komponen yang sama seperti foto (tabel + chip + popover); kolom cari pengguna ditambahkan pada kartu Kelola Pengguna. Tidak ada kolom/label foto yang diubah.
- **Keputusan desain FINAL (dikunci foto):** rumus & angka rekonsiliasi (1.300.000 / kurang 12.000); kerugian opname = nilai mutlak selisih × HPP selalu positif (7.458; 34.000); Laba Setelah Susut (4.037.500); void PIN Pemilik + alasan + kembalikan stok; penyesuaian void lintas sesi; sesi TUTUP beku; default modal awal = uang fisik sesi sebelumnya; lockout 5×30 detik; CSV UTF-8 BOM titik koma; banner kedaluwarsa manual; HPP moving average otomatis; status printer nyata; grafik tanpa library; info sen di Info Aplikasi; versi v1.0.0; keranjang tanpa baris Diskon "Rp 0"; app bar POS tanpa tombol "Menu Pemilik"; pola backup `sikasir-YYYYMMDD.db`; dua ambang kedaluwarsa (7 hari Dashboard, 14 hari laporan).

### 3.6 Data Demo Acuan (target seeder "Muat Data Demo")

Seeder idempotent, dijalankan manual lewat Pengaturan, tidak pernah otomatis pada DB produksi. Seluruh data di bawah = target yang tampak pada foto `ui-referensi/`.

- **Akun seed (hanya saat database BARU):** pemilik `fulan` / "Pak Fulan" / password `pemilik123` + PIN konfirmasi `654321`; kasir `syamsu` / "Syamsu Rizal" / PIN `123456`. Wajib bisa diganti lewat Kelola Pengguna; README memuatnya + peringatan wajib ganti sebelum operasional.
- **Kategori (6 aktif):** Minuman, Makanan, Snack, Sembako, Lainnya, +1 lagi pada foto. **Supplier (4):** PT Sumber Snack Nusantara, CV Tirta Jaya Grosir, UD Berkah Sembako Kuningan, Toko Grosir Makmur Jaya.
- **12 SKU demo (harga jual & stok pada foto; detail 8 SKU pertama: HPP sen / rasio / minimum / kedaluwarsa / barcode):** Aqua Botol 600 ml 4.000 · stok 48 (2486/24/10/2027-06-15/8992772011015); Indomie Goreng Original 3.500 · 64 (2650/48/15/2027-03-20/8996001600310); Teh Pucuk Harum 350 ml 4.500 · 26 (3100/24/10/2027-02-10/8999000600209); Chitato Sapi Panggang 68g 11.500 · 0 Habis (8900/12/10/2026-12-28/8998919111223); Ultra Milk Cokelat 250 ml 7.000 · 5 Menipis (5200/24/10/2026-12-14/8998009010101); Roma Malkist Crackers 135g 9.000 · 19 (6800/20/10/2027-04-05/8990013010212); Kopi Kapal Api Special 165g 16.500 · 14 (13200/20/10/2027-08-18/8991002101128); Kecap Bango Manis 210 ml 14.000 · 7 Menipis (10800/12/10/2026-12-09/8999589110177); SilverQueen Chunky Bar 95g 24.500 · 12; Nabati Wafer Keju 115g 8.500 · 22; Beras Ramos Setra 5 kg 74.000 · 9; Tisu Paseo Elegant 250s 13.000 · 18. Stok minimum di luar daftar: default 10.
- **Transaksi demo:** 9 nota pembelian 2 minggu (contoh foto: `INV-2026-0452` = 3 Dus Aqua @ 60.000 + 2 Dus Chitato @ 106.800 + 2 Dus Ultra @ 124.800 = **Rp 643.200**, 144 pcs, PT Sumber Snack Nusantara); penjualan ±14 hari #TRX-0041 s.d. #TRX-0048+ (contoh foto POS & Struk: #TRX-0048 = Aqua 2 + Indomie 3 + Teh Pucuk 1 = **Rp 23.000**, tunai 50.000, kembali 27.000); **5 sesi kas: #08 (28 Nov, TUTUP, selisih 0), #09 (29 Nov, TUTUP, kurang 5.000), #10 (30 Nov, TUTUP, selisih 0), #11 (01 Des, TUTUP, kurang 12.000 + catatan), #12 (02 Des, AKTIF, modal 300.000)**; audit demo (foto Stok Opname): `VOID_PENJUALAN` #TRX-0046 "Salah input jumlah barang · Rp 18.000", `STOCK_OPNAME` Roma "Sistem 24 → Fisik 19 (selisih −5 pcs · rugi Rp 34.000)", `BACKUP` "Disimpan ke backup/sikasir-20261201.db" - pelaku fulan.
- Angka agregat **per halaman** mengikuti foto masing-masing; dua halaman foto memuat nilai berbeda untuk metrik yang sama (Nilai Persediaan 2.138.000 vs 6.842.000; 64 vs 186 struk) - seeder mengikuti foto per halaman; penyamaan antar halaman = penyempurnaan opsional F4.5, bukan pelanggaran kontrak.
- **Penyempurnaan UI (2026-12-10, atas permintaan pemilik repo):** empat area disejajarkan ulang dengan foto. Dashboard: chip status memakai ikon lingkaran (`CENTANG_LINGKAR`/`SILANG_LINGKAR`) berukuran 11 px dengan teks 9,25 pt di dalam pil 20 px, baris kartu Peringatan menutup penuh lebar kartu, dan kartu menu memakai ikon 34×34. Stock Opname: formulir dibagi 53/22/25 dengan sela 20 px dan 14 px, tinggi field 34 px, kotak Dampak 46 px, serta pesan validasi/sukses memakai `Toast` sehingga tidak menyisakan baris kosong. Pembelian: tinggi baris 43 px dan chip "Pembelian tidak mengubah tanggal kedaluwarsa" setinggi 20 px dengan teks 9,25 pt. Rekonsiliasi Kas Harian: tombol **HITUNG SELISIH dihapus** karena selisih sudah dihitung otomatis setiap angka Uang Fisik berubah (deviasi sadar dari foto atas permintaan pemilik repo), diganti petunjuk satu baris; kolom Ringkasan ±550 px dan Uang Fisik ±507 px sesuai foto. Pengaturan: dialog **Tambah Pengguna** tidak lagi memuat pilihan Peran maupun isian Sandi Pemilik — akun baru otomatis berperan **KASIR** (hanya PIN), dan label/isian seluruh formulir dialog diratakan kiri dengan lebar field seragam.
- **F4.5 (2026-12-09):** paket `.deb` dibangun dengan `jpackage` lewat `packaging/buat-deb.sh` (staging hanya fat-jar agar `target/classes`, `target/test-classes`, dan `original-*.jar` tidak ikut); aplikasi dibundel dengan runtime Java 21, terpasang di `/opt/sikasir-stok`, dan muncul di menu sebagai SIKASIR-STOK. Uji offline penuh dijalankan pada network namespace tanpa jaringan; snapshot 14 layar tersimpan di `docs/snapshot/`. Rincian bukti dan checklist rubrik: §3.9.
- **F4.4 (2026-12-09):** rubrik #2 dilengkapi. `PanelSupplier` (daftar + cari + tambah/ubah/nonaktifkan/aktifkan) dan `PanelKategori` (daftar + cari + tambah/ubah/nonaktifkan/aktifkan dengan warna + urutan) diakses dari tombol "Kategori" dan "Supplier" pada baris aksi Master Data; sorotan sidebar tetap di Master Data. Panel Pengaturan mendapat kolom cari pengguna serta popover baris untuk ubah nama lengkap dan nonaktifkan/aktifkan akun tanpa mengubah tombol Ganti Sandi/Reset PIN pada foto. Kartu Dashboard "Riwayat Shift" (K1) membuka `DialogRiwayatShift` berisi modal awal, tunai penjualan, saldo seharusnya, dan daftar struk sesi AKTIF (popover void khusus PEMILIK). Link "Bantuan akses" (K2) menampilkan kontak Owner aktif dan jalur reset kredensial. Seluruh akses database tetap di SwingWorker; tidak ada aturan bisnis baru di UI.
- **F4.3 (2026-12-09):** empat layar pemilik mengikuti foto L08-L10 (Dashboard Laba/Rugi dengan kartu KPI, grafik batang omzet per hari, kategori terlaris, dan kartu susut; Laporan tiga tab — Rekap Pembelian, Stok & Kedaluwarsa, Rekon Sesi — dengan KPI, tabel berpaginasi, ekspor CSV, dan cetak; Pengaturan dengan tabel pengguna, kartu keamanan/backup, serta seed demo). Komponen L11/L12: `PanelStruk` menggambar struk 58 mm sesuai foto `Struk.png` (kepala toko, meta nota, item, ringkasan, kaki, barcode Code 39 `*TRX-nnnn*`), `DialogStruk` menyediakan pratinjau + cetak + void khusus PEMILIK, `DialogBukaSesi` memakai uang fisik sesi TUTUP terakhir sebagai modal awal, `DialogPINKonfirmasi` meminta PIN Kasir + catatan selisih, `DialogVoidPIN` meminta alasan + PIN Pemilik, `BarisPopoverAksi` menjadi menu aksi baris (transaksi & produk), dan `Toast` menampilkan notifikasi sukses/peringatan/galat. POS mengaktifkan "Cetak Struk" setelah pembayaran; Tutup Kasir mengaktifkan "Buka Sesi Kas", "Cetak Rekap", dan "Konfirmasi & Tutup Kasir". Pintu masuk void pada baris transaksi pemilik menyusul bersama dialog Riwayat Shift (F4.4, K1); service void sudah dijaga peran + PIN. Dialog Buka Sesi memakai uang fisik sesi TUTUP terakhir; pada seeder demo nilainya Rp 288.000 (modal Rp 300.000 − selisih Rp 12.000), sedangkan foto komponen menampilkan Rp 1.288.000 karena histori demo foto memuat penjualan sesi sebelumnya — perilaku service sudah benar dan angka foto tidak dipaksakan ke data demo.
- **F4.2 (2026-12-06, disempurnakan 2026-12-08):** enam layar kasir (L02-L07) mengikuti foto; bar atas POS memakai susunan foto (sesi di kiri, status printer nyata di kanan). Penyempurnaan 2026-12-08: formulir Pembelian disusun 4 kolom sejajar dengan bidang kapsul membulat (`Ui.bidangBulat`/`Ui.bidangPilihan`, panah dropdown disembunyikan per komponen), kolom Satuan berupa pil "Dus · N", kolom tabel dijamin sejajar antara judul dan isi, kartu Opname memakai kotak Dampak dua baris ("Selisih … Kerugian Susut" + nominal besar), serta tinggi numpad/saldo Tutup Kasir disamakan dengan foto. Dialog "Buka Sesi Kas", konfirmasi PIN, dan toast ditunda ke F4.3; karena itu POS menampilkan guard sesi AKTIF dan tombol pratinjau/penutupan nonaktif dengan alasan tertulis. Harness `src/test/.../TangkapanLayar` merender layar 1506×808 untuk perbandingan foto (bukan bagian fat-jar).

### 3.7 Non-Goals (dilarang dibangun tanpa persetujuan tertulis)

- Multi-terminal / jaringan / sinkronisasi cloud / akun online.
- QRIS, e-wallet, pembayaran non-tunai (kolom `metode_bayar` hanya disiapkan, fitur tidak dibangun).
- Diskon aktif, pajak resto, resep/komposisi, loyalty point, integrasi akuntansi.
- **Printer thermal 58 mm** - ditunda; struk = dialog pratinjau + cetak opsional ke printer sistem via `javax.print`.
- **Kata "Pajak" dilarang tampil di seluruh salinan UI.**
- Fitur baru hanya boleh lahir dari perubahan dokumen dinamis ini yang disetujui pemilik repo.

### 3.8 Pembaruan Dokumen & Kontinuitas Konteks

- **Baca ulang seluruh PLAN.md (terutama §3.1-§3.4) di awal setiap sesi kerja** sebelum menyentuh kode - inilah satu-satunya sumber konteks produk & teknis.
- **Setiap milestone rampung:** perbarui barisnya di tabel §3.1 (status + tanggal penyelesaian); jangan menandai selesai tanpa Quality Gates AGENTS §7 lulus.
- **Perubahan desain (skema, layar, aturan bisnis, keputusan baru):** perbarui subseksi §3 terkait pada commit yang sama; dilarang menyimpan fakta teknis di tempat lain; aturan proses tetap hanya di AGENTS.md.
- **Konflik teks vs foto:** foto menang; dokumen disesuaikan pada commit yang sama dan dilaporkan kepada pemilik repo.

### 3.9 Packaging & Verifikasi Akhir (F4.5)

- **Perintah paket:** `./packaging/buat-deb.sh` → `target/dist/sikasir-stok_1.0.0_amd64.deb`. Skrip menjalankan `mvn clean package`, menyalin HANYA `target/sikasir-stok-1.0.0.jar` ke staging, lalu memanggil `jpackage --type deb` (runtime Java 21 dibundel; desktop entry + shortcut menu; paket `sikasir-stok`, aplikasi `SIKASIR-STOK`).
- **Isi paket terverifikasi:** `dpkg-deb -I` memasang metadata `Package: sikasir-stok`, `Version: 1.0.0`, `Architecture: amd64`; `dpkg-deb -c` menunjukkan `/opt/sikasir-stok/bin/SIKASIR-STOK`, `/opt/sikasir-stok/lib/app/sikasir-stok-1.0.0.jar`, runtime Java, dan desktop entry. Tidak ada `target/classes`, `target/test-classes`, atau `original-*.jar` di dalam paket.
- **Instalasi uji:** pada host pengembangan (Arch) tidak tersedia `dpkg`; pohon paket diekstrak dengan `dpkg-deb -x` ke direktori uji lalu launcher dijalankan dari direktori kerja baru. Di Debian/Ubuntu paket yang sama dipasang dengan `sudo apt install ./target/dist/sikasir-stok_1.0.0_amd64.deb`.
- **Uji offline penuh:** launcher hasil ekstraksi dijalankan di dalam `unshare -Urn` (network namespace tanpa antarmuka jaringan selain loopback). Aplikasi menulis log "SIKASIR-STOK v1.0.0 — aplikasi siap (data/sikasir.db)" dan membuat `data/sikasir.db` lengkap dengan 10 tabel; artinya startup, bootstrap skema, dan seed akun tidak membutuhkan jaringan. Seluruh 145 unit test juga dijalankan dengan `mvn -o test` di dalam namespace yang sama dan hijau.
- **Snapshot eksekusi:** `docs/snapshot/01-login.png` s.d. `14-dialog-buka-sesi.png`, ukuran 1506×808, dihasilkan harness `TangkapanLayar` dari data demo. Berkas ini bukti eksekusi (bukan bagian fat-jar/paket).
- **Checklist rubrik 4 syarat (semua terpenuhi):**

| # | Syarat | Bukti | Status |
|---|---|---|---|
| 1 | Login 2 peran, kata sandi/PIN di-hash | `AuthServiceTest`, `HashUtilTest`; `users.password_hash`/`pin_hash` berformat `pbkdf2$iterasi$salt$hash`, salt unik, verifikasi konstant-time; layar login `docs/snapshot/01-login.png` | ✅ |
| 2 | 3 modul master CRUD + cari (Produk, Supplier, Pengguna; + Kategori) | `MasterServiceTest` + `ProdukDaoTest`/`SupplierDaoTest`/`KategoriDaoTest`/`UserDaoTest`; UI `PanelInventaris`, `PanelSupplier`, `PanelKategori`, kolom cari pengguna di `PanelPengaturan` | ✅ |
| 3 | Modul transaksi commit/rollback | `PenjualanServiceTest`, `PembelianServiceTest`, `SesiServiceTest`, `OpnameServiceTest`, `TxTest`, `AlurOperasionalTest` (POS + Pembelian + void + opname + tutup sesi) | ✅ |
| 4 | Model-DAO-View + PreparedStatement 100% | Struktur paket `model`/`dao`/`service`/`ui`/`db`; `SqlsTest` + `LaporanDaoTest`; cek AGENTS §2.4 (query CRUD hanya di `dao`, tanpa concat SQL) kosong | ✅ |

- **Quality Gates akhir (2026-12-09):** `mvn clean package` sukses; `mvn test` 145 test, 0 gagal; seluruh cek §2.4 kosong (tidak ada `System.out.println`/`printStackTrace`, SQL CRUD di luar `dao`/`db`, concat SQL, TODO/FIXME, atau kata "Pajak"); paket `.deb` 51 MB terbentuk.
