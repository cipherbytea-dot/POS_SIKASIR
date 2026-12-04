# SIKASIR-STOK

Aplikasi kasir & manajemen stok **Kantin Masjid Baiturrahman** — desktop **offline-first, single-terminal**, satu file database SQLite. Tanpa server, tanpa internet.

> Status: **Fase 1 (backend)** — lihat `PLAN.md` §3.1 untuk roadmap dan status milestone.

## Persyaratan

- OpenJDK 21
- Maven 3.9+
- sqlite3 (opsional, untuk inspeksi DB)

## Membangun & menjalankan

```bash
mvn clean package          # build → target/sikasir-stok-1.0.0.jar
mvn test                   # unit test (JUnit 5)
mvn compile exec:java -Dexec.mainClass=com.sikasir.stok.Main   # run mode development
java -jar target/sikasir-stok-1.0.0.jar                        # run hasil build
```

Database dibuat otomatis di `data/sikasir.db` saat pertama kali dijalankan.

## Kredensial awal (hanya database BARU / demo)

| Peran | Username | Kredensial |
|---|---|---|
| PEMILIK | `fulan` (Pak Fulan) | password `pemilik123` + PIN konfirmasi `654321` |
| KASIR | `syamsu` (Syamsu Rizal) | PIN `123456` |

> **PERINGATAN:** seluruh kredensial di atas HANYA untuk database baru/demo dan **WAJIB diganti** lewat menu Kelola Pengguna sebelum dipakai operasional. Jangan pernah membagikan atau meng-commit `data/sikasir.db`.

## Backup & restore

- Backup: menu Pengaturan → Backup (menyalin `data/sikasir.db` menjadi `backup/sikasir-YYYYMMDD.db`).
- Restore manual: tutup aplikasi, lalu salin file backup kembali menjadi `data/sikasir.db`.

## Struktur

Lihat `AGENTS.md` (kontrak kerja) dan `PLAN.md` (arsitektur & rencana teknis) di root proyek.
