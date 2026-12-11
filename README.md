# SIKASIR-STOK

Aplikasi desktop (Java Swing + SQLite) untuk mencatat penjualan tunai, pembelian/kulakan, stok, HPP, sesi kas, dan laporan usaha
Kantin Masjid Baiturrahman, Kuningan. Proyek mata kuliah Pemrograman Desktop (TINFCW242108), Universitas Kuningan.
**Pengumpulan Tahap 2: Implementasi Aplikasi.**

Status pengembangan: **Fase 1-4.5 selesai**, 145 unit test hijau, paket `.deb` terbentuk, dan aplikasi teruji berjalan offline.
Rincian milestone dan bukti verifikasi ada di `PLAN.md` §3.1 dan §3.9.

| | |
|---|---|
| Pembuat | M. Afif Al Falah (NIM 20250810130) |
| Kelas / Rombel | TINFC-2025-03 |
| Mata kuliah | Pemrograman Desktop (TINFCW242108) |
| Dosen pengampu | Rio Andriyat Krisdiawan, S.Kom., M.Kom. |
| Program studi | S1 Teknik Informatika, Universitas Kuningan |
| Periode | 2026 Ganjil (Tahap 2: Implementasi Aplikasi) |

## Status modul (Tahap 2)
| Modul | Status |
|---|---|
| Login dua peran, kata sandi/PIN PBKDF2 + salt unik, lockout 5×30 detik, audit `LOGIN_GAGAL` | Selesai |
| Master data: Produk (+ Kategori), Supplier, Pengguna CRUD, cari, filter, nonaktifkan (`aktif = 0`) | Selesai |
| POS Kasir: keranjang, bayar tunai, kembalian, snapshot harga & HPP, commit/rollback | Selesai |
| Pembelian/Kulakan: nota per dus/pcs, konversi dus→pcs, HPP moving average | Selesai |
| Sesi kas: buka/tutup, rekonsiliasi laci; tutup wajib PIN Kasir, sesi TUTUP beku | Selesai |
| Void transaksi: PIN Pemilik + alasan wajib, status `VOID`, stok kembali, audit | Selesai |
| Stok Opname: kerugian = nilai absolut selisih × HPP, audit `STOCK_OPNAME` append-only | Selesai |
| Laporan pemilik: Laba/Rugi, Rekap Pembelian, Stok & Kedaluwarsa, Rekonsiliasi Kas, ekspor CSV | Selesai |
| Backup satu berkas, seeder data demo, pengaturan printer & pengguna | Selesai |
| Paket distribusi `.deb`, uji offline, snapshot eksekusi | Selesai |

## Peran dan hak akses
| | Kasir | Owner (Pemilik) |
|---|---|---|
| Dashboard | operasional harian: KPI, menu, aktivitas, peringatan | laba/rugi, tren omzet, kategori, kerugian susut |
| POS Kasir | catat penjualan tunai | - |
| Master Data | Produk, Supplier, Kategori (CRUD + cari) | - |
| Pembelian/Kulakan | catat nota pembelian per dus/pcs | - |
| Stok Opname | catat opname dan audit | - |
| Tutup Kasir | buka/tutup sesi, rekonsiliasi laci; tutup wajib PIN Kasir | - |
| Void transaksi | - | PIN Pemilik + alasan wajib |
| Laporan | - | Rekap Pembelian, Stok & Kedaluwarsa, Rekonsiliasi Kas |
| Pengguna, printer, backup, seeder | - | ya |

**Pencatatan transaksi hanya oleh Kasir** (penjualan, pembelian/kulakan, stok opname, tutup kasir). Owner hanya melihat
laporan, mengelola pengguna/pengaturan, dan melakukan void. Pembatasan menu diterapkan per peran; aksi sensitif dijaga di
layer service: void wajib **PIN Pemilik + alasan**, tutup sesi wajib **PIN Kasir**, sesi TUTUP beku, dan transaksi yang sudah
selesai tidak dapat diedit/dihapus. Audit log append-only mencatat `LOGIN_GAGAL`, `VOID_PENJUALAN`, `STOCK_OPNAME`,
`EDIT_MASTER`, dan `BACKUP`.

## Sumber data
| Data | Sumber |
|---|---|
| Data master produk (12 SKU: nama, kategori, harga jual, HPP, rasio dus, stok) | **Foto acuan UI** (`ui-referensi/`) yang menjadi acuan tampilan dan data demo |
| Data transaksi (penjualan, pembelian/kulakan, sesi kas, opname) | **Simulasi** oleh `SeederService`, disusun mengikuti pola usaha kantin |
| Data supplier dan akun pengguna | **Simulasi** untuk pengujian dan presentasi |

Data transaksi dan supplier bukan catatan operasional resmi kantin; seluruhnya disimulasikan untuk demo. Data master
produk mengikuti foto acuan agar tampilan dan angka demo konsisten.

## Akun awal
`fulan` / `pemilik123` + PIN `654321` (Owner/Pemilik), `syamsu` / PIN `123456` (Kasir). Akun ini hanya dibuat saat
**database BARU** dan hanya untuk pengujian/presentasi; **WAJIB diganti** lewat Pengaturan → Kelola Pengguna sebelum
dipakai operasional. Jangan membagikan atau meng-commit `data/sikasir.db`.

## Basis data
Database SQLite dibuat otomatis di `data/sikasir.db` saat aplikasi pertama kali dijalankan: **10 tabel** (8 tabel inti +
`sesi_kasir` + `audit_log`), indeks, dan akun seed hanya untuk database baru. Skema: `src/main/resources/skema.sql`;
rincian kolom dan relasi: `PLAN.md` §3.2. Tidak perlu MySQL/XAMPP atau impor SQL.

**Data demo (opsional, untuk presentasi):** pada database kosong, buka Pengaturan → Backup & Seeder Demo →
**Muat Data Demo**. Data yang dimuat: 12 SKU, 9 nota pembelian, 5 sesi kas, serta riwayat penjualan ±14 hari. Seluruh
transaksi di data demo adalah simulasi, bukan catatan resmi kantin.

**Backup dan restore:** menu Pengaturan → Backup & Seeder Demo → **Buat Backup Sekarang** menyalin `data/sikasir.db`
menjadi `backup/sikasir-YYYYMMDD.db`.
Untuk restore, tutup aplikasi, salin berkas backup kembali menjadi `data/sikasir.db`, lalu jalankan ulang aplikasi.
Folder `data/` dan `backup/` tidak di-commit (lihat `.gitignore`).

## Laporan (4 laporan, menu Laporan dan Dashboard Pemilik)
| No | Laporan | Jenis | Owner (Pemilik) | Kasir |
|---|---|---|---|---|
| 1 | Laba/Rugi (Dashboard Pemilik) | Ringkasan periode: omzet, laba kotor, kerugian susut, laba setelah susut, tren 7 hari, per kategori | ya | - |
| 2 | Rekap Pembelian | Rekap nota per supplier + KPI stok masuk | ya | - |
| 3 | Stok & Kedaluwarsa | Valuasi stok + daftar kedaluwarsa ≤ 14 hari | ya | - |
| 4 | Rekonsiliasi Kas (Riwayat Shift) | Riwayat sesi AKTIF/TUTUP + selisih laci + KPI | ya | - |

Ketiga tab menu Laporan mendukung **Export CSV** (UTF-8 BOM, pemisah titik koma) dan **Cetak PDF** melalui dialog
sistem. Grafik memakai `Graphics2D`, tanpa library chart. Struk 58 mm (POS → Cetak Struk, atau Riwayat) bukan bagian
dari empat laporan; kepala struk mengikuti **KANTIN MASJID BAITURRAHMAN**.

## Struktur
```
sikasir-stok/
|-- pom.xml                         Maven: dependensi + fat-jar (shade)
|-- AGENTS.md                       Kontrak kerja dan batasan proyek
|-- PLAN.md                         Arsitektur, skema, status milestone
|-- packaging/buat-deb.sh           Skrip paket .deb via jpackage
|-- ui-referensi/                   14 foto acuan UI
|-- docs/snapshot/                  Tangkapan layar eksekusi 1506x808
|-- data/                           sikasir.db + preferensi.properties (gitignored)
|-- backup/                         hasil backup (gitignored)
`-- src/
    |-- main/java/com/sikasir/stok/
    |   |-- Main.java               Titik masuk
    |   |-- model/                  10 POJO (User, Produk, Penjualan, SesiKasir, ...)
    |   |-- dao/                    11 kelas: SEMUA SQL di sini, PreparedStatement
    |   |-- service/                9 service + ServiceException (aturan bisnis)
    |   |-- db/                     Koneksi (2 PRAGMA), Skema, Tx (commit/rollback)
    |   |-- ui/                     44 kelas Swing (shell, login, 12 layar, dialog)
    |   `-- util/                   FormatUang (sen), HashUtil (PBKDF2), tanggal, CSV
    |-- main/resources/skema.sql     DDL 10 tabel + seed akun
    `-- test/java/com/sikasir/stok/ 145 unit test JUnit 5 + harness snapshot ui
```

## Teknologi
Java 21, Swing + FlatLaf 3.5.4, SQLite via sqlite-jdbc 3.50.3.0, JUnit 5, Maven 3.9+, jpackage.
Offline-first: tanpa server, internet, atau sinkronisasi.

## Menjalankan
**IDE:** buka folder ini sebagai proyek Maven (NetBeans 12 atau lebih baru, atau VS Code dengan *Extension Pack for Java*),
lalu jalankan `com.sikasir.stok.Main`.

1. Prasyarat: OpenJDK 21 dan Maven 3.9+ untuk membangun. (Komputer tujuan tidak perlu JDK bila memakai paket `.deb`.)
2. Bangun proyek dengan `mvn clean package`, atau jalankan mode development:
   `mvn compile exec:java -Dexec.mainClass=com.sikasir.stok.Main`.
3. Jalankan hasil build: `java -jar target/sikasir-stok-1.0.0.jar`.
4. Database `data/sikasir.db` dibuat otomatis; masuk dengan salah satu akun awal di atas.

Folder kerja `data/` dan `backup/` selalu dibuat relatif terhadap direktori tempat aplikasi dijalankan.

## Paket distribusi (siap pakai tanpa IDE)
```bash
./packaging/buat-deb.sh
sudo apt install ./target/dist/sikasir-stok_1.0.0_amd64.deb
```
Setelah terpasang, aplikasi tersedia di menu aplikasi sebagai **SIKASIR-STOK** dan dapat dijalankan langsung:
`/opt/sikasir-stok/bin/SIKASIR-STOK`. Paket membawa runtime Java 21 sendiri, jadi komputer tujuan tidak perlu memasang
JDK. Aplikasi berjalan sepenuhnya offline: tidak ada koneksi jaringan, server, atau sinkronisasi.

**Lokasi data pada aplikasi terpasang:** database dan backup mengikuti direktori kerja peluncur. Bila dijalankan dari
menu, direktori kerja adalah folder home pengguna sehingga data berada di `~/data/sikasir.db` dan backup di `~/backup/`.
Untuk memakai folder khusus, jalankan launcher dari folder tersebut:
```bash
mkdir -p ~/sikasir-stok && cd ~/sikasir-stok
/opt/sikasir-stok/bin/SIKASIR-STOK
```

## Uji fungsi mandiri
Setelah proyek dibangun, jalankan `mvn test`, **145 unit test JUnit 5**. Setiap service dan DAO memiliki test, termasuk
rollback transaksi (`TxTest`), alur satu hari operasional (`AlurOperasionalTest`), FK yatim, anti-minus stok, HPP moving
average, rekonsiliasi, dan lockout 5×30 detik. Test memakai SQLite `:memory:` atau berkas sementara sehingga tidak
mengubah `data/sikasir.db`.

## Membuat JAR
```
mvn clean package
```
Hasil: `target/sikasir-stok-1.0.0.jar` (fat-jar dengan seluruh dependensi). Jalankan dengan
`java -jar target/sikasir-stok-1.0.0.jar`; folder `data/` dan `backup/` tetap relatif terhadap direktori kerja.
