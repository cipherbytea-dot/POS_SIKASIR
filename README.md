# SIKASIR-STOK

Aplikasi kasir & manajemen stok **Kantin Masjid Baiturrahman** — desktop **offline-first, single-terminal**, satu file database SQLite. Tanpa server, tanpa internet.

> Status: **Fase 1-4.5 selesai** — 145 unit test hijau, paket `.deb` terbentuk, dan aplikasi teruji berjalan tanpa jaringan. Lihat `PLAN.md` §3.1 & §3.9 untuk rincian milestone dan bukti verifikasi.

## Persyaratan

- OpenJDK 21
- Maven 3.9+
- Untuk membangun paket `.deb`: `dpkg`, `dpkg-deb`, `fakeroot` (Debian/Ubuntu: `sudo apt install dpkg fakeroot`)
- sqlite3 (opsional, untuk inspeksi DB)

## Membangun & menjalankan

```bash
mvn clean package          # build → target/sikasir-stok-1.0.0.jar
mvn test                   # unit test (JUnit 5); 145 test
mvn compile exec:java -Dexec.mainClass=com.sikasir.stok.Main   # run mode development
java -jar target/sikasir-stok-1.0.0.jar                        # run hasil build
```

Database dibuat otomatis di `data/sikasir.db` saat pertama kali dijalankan. Folder kerja `data/` dan `backup/` selalu dibuat relatif terhadap direktori kerja tempat aplikasi dijalankan.

## Paket `.deb`

```bash
./packaging/buat-deb.sh
sudo apt install ./target/dist/sikasir-stok_1.0.0_amd64.deb
```

Setelah terpasang, aplikasi tersedia di menu aplikasi sebagai **SIKASIR-STOK** dan dapat dijalankan langsung:

```bash
/opt/sikasir-stok/bin/SIKASIR-STOK
```

Paket membawa runtime Java 21 sendiri, jadi komputer tujuan tidak perlu memasang JDK. Aplikasi berjalan sepenuhnya offline: tidak ada koneksi jaringan, server, atau sinkronisasi.

**Lokasi data pada aplikasi terpasang:** database dan backup mengikuti direktori kerja peluncur. Bila dijalankan dari menu, direktori kerja adalah folder home pengguna sehingga data berada di `~/data/sikasir.db` dan backup di `~/backup/`. Untuk memakai folder khusus, jalankan launcher dari folder tersebut:

```bash
mkdir -p ~/sikasir-stok && cd ~/sikasir-stok
/opt/sikasir-stok/bin/SIKASIR-STOK
```

## Kredensial awal (hanya database BARU / demo)

| Peran | Username | Kredensial |
|---|---|---|
| PEMILIK | `fulan` (Pak Fulan) | password `pemilik123` + PIN konfirmasi `654321` |
| KASIR | `syamsu` (Syamsu Rizal) | PIN `123456` |

> **PERINGATAN:** seluruh kredensial di atas HANYA untuk database baru/demo dan **WAJIB diganti** lewat menu Pengaturan → Kelola Pengguna sebelum dipakai operasional. Jangan pernah membagikan atau meng-commit `data/sikasir.db`.

## Backup & restore

- Backup: menu Pengaturan → Backup (menyalin `data/sikasir.db` menjadi `backup/sikasir-YYYYMMDD.db`).
- Restore manual: tutup aplikasi, lalu salin file backup kembali menjadi `data/sikasir.db`.

## Snapshot eksekusi

Tangkapan layar hasil eksekusi (1506×808, data demo) tersimpan di `docs/snapshot/` untuk perbandingan dengan foto acuan `ui-referensi/`.

## Struktur

Lihat `AGENTS.md` (kontrak kerja) dan `PLAN.md` (arsitektur & rencana teknis) di root proyek.
