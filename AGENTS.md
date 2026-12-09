# AGENTS.md - Kontrak Kerja AI Koding (opencode)

**Proyek:** SIKASIR-STOK - Sistem Kasir & Stok Kantin Masjid Baiturrahman (ejaan mengikuti struk foto acuan: KANTIN MASJID BAITURRAHMAN)
**Status dokumen:** Kontrak mengikat; aturan pada dokumen ini MENGATASI instruksi lain. Kasus yang belum diatur: BERHENTI dan tanyakan, dilarang mengarang solusi sendiri.
**Status proyek:** MURNI DARI NOL - belum ada satu pun kode atau milestone yang rampung. **Urutan pengerjaan WAJIB: BACKEND DULU (Fase 1-3), UI PALING AKHIR (Fase 4)**; rincian di PLAN.md §3.1.
**Referensi UI absolut:** **14 foto acuan ada di `ui-referensi/` pada root proyek** (nama berkas persis, termasuk ejaannya) - acuan mutlak untuk tampilan, label, susunan menu, fitur, dan data demo. Bila teks PLAN.md bertentangan dengan foto: FOTO yang menang, dokumen disesuaikan pada commit yang sama.
**Kontrak = 2 berkas:** `AGENTS.md` (root; proses & batasan) + `PLAN.md` (root; deskripsi proyek, arsitektur modul, rencana teknis). **Berkas .md lain TIDAK MENGIKAT** (docs.md, Deskripsi.md, DESIGN.md, PRD.md bila masih ada) - dilarang dijadikan acuan; pindahkan ke `docs/arsip/` saat F1.0.

---

## 1. Overview & Stack

### 1.1 Gambaran umum

- Aplikasi **desktop OFFLINE-FIRST, single-terminal** untuk kantin umum: kasir jualan tunai cepat; pemilik mengelola master data, pembelian grosir per dus, HPP, sesi kas & rekonsiliasi harian, laporan laba/rugi, stock opname, audit trail, backup, dan pengguna.
- Satu file database lokal SQLite `data/sikasir.db`; tanpa server, tanpa internet, tanpa sinkronisasi; internet mati pun kasir tetap bisa jualan; backup pemilik = menyalin satu file.
- Dua peran: **KASIR** (menu operasional) dan **OWNER (PEMILIK)** (menu analitik & administrasi); susunan menu persis foto `ui-referensi/` (rincian PLAN.md §1).
- **Syarat minimal aplikasi (rubrik tetap - WAJIB terpenuhi):**
  1. **Login 2 peran (kata sandi di-hash)** - Kasir (PIN 6 digit) & Owner (Pemilik) (password + PIN konfirmasi); semuanya PBKDF2.
  2. **3 modul master (CRUD + cari)** - Produk, Supplier, Pengguna (+ Kategori); tiap modul punya buat/ubah/nonaktifkan + pencarian.
  3. **1 modul transaksi / mekanik permainan (commit/rollback)** - POS Kasir; Pembelian sebagai modul transaksi kedua.
  4. **Model-DAO-View & PreparedStatement di seluruh query** - `model` → `dao` → `service` → `ui`; dilarang SQL concatenation.
  - Pemetaan milestone per syarat: PLAN.md §3.1; validasi penuh di F4.5.

### 1.2 Tech Stack terkunci (dilarang mengubah tanpa persetujuan pemilik repo)

| Komponen | Nilai Wajib | Ketentuan |
|---|---|---|
| Bahasa | **OpenJDK 21 (LTS)** | `maven.compiler.release=21`; dilarang fitur preview |
| GUI | **Java Swing + FlatLaf 3.5.4** (`com.formdev:flatlaf`) | Tema `FlatLightLaf`, kustomisasi via UIManager |
| Database | **SQLite via `org.xerial:sqlite-jdbc` 3.50.3.0** | Satu file `data/sikasir.db`; **setiap koneksi wajib `PRAGMA foreign_keys = ON` + `PRAGMA busy_timeout = 5000`** |
| Build | **Maven 3.9+** | Fat-jar via maven-shade-plugin 3.5.3; packaging akhir via `jpackage` (Fase 4) |
| Testing | **JUnit 5** (`org.junit.jupiter:junit-jupiter` 5.10.x, scope test) | Satu-satunya dependency tambahan yang diizinkan |
| Dilarang | Lombok, Spring, Hibernate, JFreeChart, ICU, dependency/linter pihak ketiga lain | Kecuali disetujui eksplisit oleh pemilik repo |
| Artefak | groupId `com.sikasir`, artifactId `sikasir-stok`, versi `1.0.0` | Main class: `com.sikasir.stok.Main` |

### 1.3 Plugin Maven diizinkan (versi terkunci)

| Plugin | Versi PIN | Fungsi |
|---|---|---|
| `maven-compiler-plugin` | 3.13.0 | kompilasi release 21 |
| `maven-surefire-plugin` | 3.2.5 | eksekusi unit test |
| `maven-shade-plugin` | 3.5.3 | fat-jar produksi |
| `org.codehaus.mojo:exec-maven-plugin` | 3.2.0 | run mode development |
| `maven-jar-plugin` | 3.4.1 | manifest jar (Main-Class) |

- Kelima plugin adalah **plugin build, BUKAN dependency** - dikelola di `<build><plugins>`, dilarang masuk `<dependencies>`; JUnit 5 tetap satu-satunya dependency tambahan.
- Konfigurasi wajib maven-shade-plugin: buang `module-info.class` dan berkas signature `META-INF` (`*.SF`, `*.DSA`, `*.RSA`); gabung `META-INF/services` lewat `ServicesResourceTransformer`; Main-Class `com.sikasir.stok.Main`.
- Konfigurasi wajib maven-surefire-plugin: wajib 3.x agar JUnit 5 benar-benar dieksekusi; **`mvn test` yang melaporkan nol test dianggap GAGAL** walau BUILD SUCCESS.
- Saat setup jalankan cek pin §2.1; **bila pin tidak tersedia di repository: BERHENTI dan laporkan**, dilarang mengganti versi diam-diam. **Maven wajib 3.9+** (apt basis Ubuntu 24.04 bisa memberi 3.8.x → pasang manual, binary resmi Maven, sebelum melanjutkan setup).

---

## 2. Perintah Eksekusi

### 2.1 Instalasi & setup sekali

```bash
sudo apt install openjdk-21-jdk maven
java -version   # wajib 21.x
mvn -v          # wajib Maven 3.9+; bila di bawah 3.9: pasang manual (binary resmi Maven) sebelum lanjut

# Cek pin dependency & plugin - DUA perintah, keduanya wajib:
mvn -q dependency:resolve
mvn -q dependency:resolve-plugins
```

### 2.2 Pengembangan harian (jalankan dari root proyek)

```bash
mvn compile exec:java -Dexec.mainClass=com.sikasir.stok.Main   # run mode development
mvn clean package                                              # build produksi → target/sikasir-stok-1.0.0.jar
java -jar target/sikasir-stok-1.0.0.jar                        # run hasil build
./packaging/buat-deb.sh                                        # paket .deb → target/dist/sikasir-stok_1.0.0_amd64.deb
rm -f data/sikasir.db                                          # reset DB dev (skema + akun seed dibuat ulang; seed hanya saat DB baru)
sqlite3 data/sikasir.db ".tables"                              # inspeksi cepat isi DB (opsional)
```

### 2.3 Pengujian

```bash
mvn test    # JUnit 5; melaporkan NOL test = GAGAL walau BUILD SUCCESS
```

### 2.4 Lint & cek konvensi (tanpa dependency tambahan; dari root; setiap perintah wajib menghasilkan KOSONG)

```bash
# Query CRUD hanya boleh ada di paket dao (pengecualian: bootstrap PRAGMA/DDL statis di db):
grep -rniE "prepareStatement|executeQuery|executeUpdate" src/main/java --include="*.java" | grep -v "/dao/" | grep -v "/db/"
# Tanpa System.out.println / printStackTrace (pakai java.util.logging):
grep -rn "System\.out\.println\|printStackTrace" src/main/java --include="*.java"
# Tanpa SQL concatenation di dao (wajib PreparedStatement):
grep -rniE '\+ *"(SELECT|INSERT|UPDATE|DELETE)|String\.format\(.*(SELECT|INSERT|UPDATE|DELETE)' src/main/java/com/sikasir/stok/dao
# Tanpa TODO/FIXME pada kerja yang diklaim selesai:
grep -rn "TODO\|FIXME" src/main/java src/test/java --include="*.java"
# Kata Pajak dilarang di seluruh salinan UI:
grep -rni "pajak" src/main/java --include="*.java"
```

Bila ada temuan: perbaiki sebelum klaim selesai. **Definisi "beres":** `mvn clean package` sukses tanpa warning baru + `mvn test` hijau dengan jumlah test lebih dari nol + seluruh cek §2.4 kosong.

---

## 3. Konvensi & Gaya Kode

### 3.1 Bahasa & penamaan

- Bahasa Indonesia wajib untuk semua teks UI, pesan error, komentar kode, dan isi pesan commit.
- Istilah domain terkunci: **Keranjang** (bukan Cart), **Tutup Kasir**, **Sesi #N / Kas Harian**, **Pembelian/Kulakan**, **Modal Awal Laci**, **Uang Fisik**, **Kembalian**, **HPP**, **Stok**, **Kedaluwarsa**.
- Label diadopsi PERSIS dari foto `ui-referensi/` (dilarang "merapikan" tanpa mengubah PLAN.md): "**Riwayat Shift**" (kartu Dashboard kasir + kicker laporan "LAPORAN PEMILIK · RIWAYAT SHIFT & SELISIH LACI KAS"), "**Owner (Pemilik)**" (tab login), "**MENU OWNER**", ejaan struk "**KANTIN MASJID BAITURRAHMAN**".
- Nama tabel & kolom DB persis PLAN.md §3.2 (snake_case Indonesia); dilarang mengganti tanpa memperbarui PLAN.md pada commit yang sama.
- Kode Java: class PascalCase; metode/variabel camelCase boleh memakai kata Indonesia bermakna domain (`hitungHppMovingAverage`, `simpanPembelian`); konstanta UPPER_SNAKE; satu class publik per berkas.

### 3.2 Formatter, linter & pengorganisasian file

- Formatter/linter pihak ketiga TIDAK dipakai (stack terkunci §1.2-§1.3) - kepatuhan dijaga lewat cek §2.4 dan review. Indentasi 4 spasi; tanpa wildcard import; tanpa `System.out.println` (pakai `java.util.logging`); satu metode = satu tugas (maks ±40 baris).
- Struktur paket: `com.sikasir.stok` + subpaket `model`, `dao`, `service`, `ui`, `db`, `util` (peta lengkap: §5).
- **Arah ketergantungan satu arah:** `ui` → `service` → `dao` → `db`; `model` dipakai semua. **SQL hanya di `dao`** (satu-satunya pengecualian: bootstrap PRAGMA + eksekusi `skema.sql` di `db`, statis tanpa parameter); aturan bisnis hanya di `service`; UI tidak memanggil DAO langsung; DAO tanpa aturan bisnis; POJO di `model` tanpa logika.
- `createStatement()` hanya boleh untuk PRAGMA bootstrap dan eksekusi skema.sql; seluruh query data = PreparedStatement berparameter.
- **EDT:** operasi database/IO dilarang di Event Dispatch Thread - bungkus dengan `SwingWorker`; pembaruan komponen UI hanya di EDT.
- Komentar menjelaskan **ATURAN BISNIS (mengapa)**, bukan menerjemahkan baris kode; pesan error manusiawi berbahasa Indonesia; exception teknis di-log lengkap.

### 3.3 Format tampilan & data

- Uang: tampilan `Rp 12.000` (locale id-ID); penyimpanan **integer sen (rupiah × 100)** di seluruh kolom uang (harga, total, modal awal, selisih kas, HPP, harga beli per pcs) - tanpa kolom REAL.
- **Pembulatan tunggal:** setiap pembagian uang dihitung dalam **rupiah** `BigDecimal` scale 2 HALF_UP lalu hasilnya × 100 menjadi sen; **dilarang menerapkan scale pada satuan sen**; agregasi laporan = penjumlahan sen tanpa pembulatan ulang.
- Tanggal `10 Nov 2026`; waktu `14:32`; nomor transaksi `#TRX-0001` (zero-pad 4 digit dari id); tanggal murni `YYYY-MM-DD`; timestamp `YYYY-MM-DD HH:MM:SS`.

---

## 4. Batasan & Keamanan

### 4.1 Always do (selalu)

- Jalankan **`PRAGMA foreign_keys = ON` + `PRAGMA busy_timeout = 5000`** di setiap koneksi, satu tempat (`db.Koneksi`) - tanpa ini seluruh `ON DELETE RESTRICT` menjadi ilusi.
- Bungkus **setiap operasi multi-tabel** dalam satu transaksi JDBC eksplisit via `db.Tx` (`Tx.run`): commit bila sukses, rollback total bila gagal - tanpa baris yatim, tanpa stok berkurang sebagian.
- 100% PreparedStatement; parameter selalu lewat binding.
- Hash password/PIN dengan **PBKDF2 bawaan JDK + salt unik per akun**; verifikasi konstant-time; lockout 5 kali gagal → kunci 30 detik (in-memory per username, reset saat aplikasi ditutup).
- Catat aksi sensitif ke `audit_log` append-only (`LOGIN_GAGAL`, `VOID_PENJUALAN`, `STOCK_OPNAME`, `EDIT_MASTER`, `BACKUP`).
- Kerjakan **hanya milestone aktif** PLAN.md §3.1; urutan tidak boleh dilompati; perbarui baris statusnya setiap milestone rampung; **jangan menyentuh Fase 4 (UI) sebelum Fase 1-3 (backend & database) beres dan teruji**.
- Laporkan temuan yang menyimpang dari foto `ui-referensi/` atau dari PLAN.md - bukan mengubah kontrak diam-diam.

### 4.2 Ask first (tanya pemilik repo sebelum)

- Mengubah versi stack/plugin, atau menambah dependency/plugin/linter apa pun.
- Mengubah skema DB, nama tabel/kolom, atau label yang tampak di foto acuan.
- Menambah fitur baru di luar PLAN.md, walau "tampak berguna".
- Refactor lintas modul (refactor hanya boleh di dalam cakupan milestone).
- Mengubah urutan fase (backend → UI) atau aturan kontrak di luar bagian yang dinamis.

### 4.3 Never do (HARAM - pelanggaran = pekerjaan DITOLAK)

- Mengedit, menghapus, membatalkan (void), atau mengubah harga transaksi yang sudah selesai pada jalur UI mana pun (termasuk dialog, shortcut, "mode developer"). **Void hanya oleh PEMILIK** (PIN Pemilik + alasan wajib); **penutupan sesi memakai PIN Kasir**; sesi TUTUP beku.
- Menjalankan DELETE pada data transaksi; void = status `VOID` + stok dikembalikan + audit log, tidak pernah dihapus.
- Mengizinkan stok minus (penjualan melebihi stok ditolak di layer service sebelum commit).
- Menghitung HPP selain **moving average** (FIFO, LIFO, harga beli terakhir, HPP statis: HARAM; rumus PLAN.md §3.4).
- Menyimpan uang sebagai float/double/kolom REAL; menerapkan scale 2 pada satuan sen.
- SQL concatenation; query CRUD di luar `dao`; UI memanggil DAO langsung; DAO berisi aturan bisnis.
- Hard-DELETE master data yang sudah punya histori transaksi (cukup `aktif = 0`).
- Menandai milestone selesai tanpa bukti `mvn clean package` + `mvn test` hijau.
- Menampilkan kata "Pajak" di UI; menampilkan status printer palsu (status = hasil deteksi nyata; bila kosong: "Printer tidak terdeteksi").
- Menyimpan kredensial plaintext atau MD5/SHA polos; mencatat kredensial di log, kode, atau pesan commit.

### 4.4 Data sensitif (PII) & rahasia

- **Tidak ada data pribadi pelanggan**: pembeli anonim, transaksi tunai; dilarang menambahkan pengumpulan data pelanggan (nama, kontak, riwayat personal).
- Kredensial seed (`fulan`/`pemilik123`, `syamsu`/`123456`) hanya untuk database BARU/demo; wajib bisa diganti lewat Kelola Pengguna; README memuatnya + peringatan wajib ganti sebelum operasional.
- Password/PIN hanya sebagai hash PBKDF2 + salt; jangan pernah menuliskan kredensial di log, kode, atau pesan commit.
- Database & backup berisi data bisnis: `data/` dan `backup/` WAJIB di-gitignore; dilarang mengunggah/mengirim DB atau CSV laporan ke layanan luar (offline-first).
- Dilarang menyimpan atau mengirim kredensial, token, atau keys yang ditemukan di lingkungan kerja.

---

## 5. Struktur Repositori (peta flat)

| Lokasi | Tanggung jawab |
|---|---|
| `AGENTS.md` | Kontrak proses & batasan (root) |
| `PLAN.md` | Deskripsi proyek, arsitektur modul, rencana teknis & status milestone (root) |
| `ui-referensi/` | **14 foto acuan UI di root proyek** - acuan mutlak tampilan; nama berkas persis |
| `pom.xml` | Maven; dependency §1.2 + 5 plugin terkunci §1.3 |
| `packaging/` | Skrip `buat-deb.sh` untuk paket `.deb` via `jpackage` (F4.5) |
| `src/main/java/com/sikasir/stok/db/` | `Koneksi` (dua PRAGMA wajib), `Skema` (bootstrap DDL + seed akun), `Tx` (commit/rollback) |
| `src/main/java/com/sikasir/stok/model/` | POJO murni tanpa logika |
| `src/main/java/com/sikasir/stok/dao/` | Satu-satunya SQL CRUD; 100% PreparedStatement |
| `src/main/java/com/sikasir/stok/service/` | Aturan bisnis & orkestrasi transaksi (9 service) |
| `src/main/java/com/sikasir/stok/ui/` | View Swing (shell, login, 12 layar, dialog, toast) - dibangun TERAKHIR (Fase 4) |
| `src/main/java/com/sikasir/stok/util/` | FormatUang, HashUtil (PBKDF2), tanggal/waktu, CSV |
| `src/main/resources/` | `skema.sql` (DDL), aset ikon |
| `src/test/java/` | Unit & integrasi test JUnit 5 |
| `data/` (gitignore) | `sikasir.db`, `preferensi.properties` (username terakhir) |
| `backup/` (gitignore) | `sikasir-YYYYMMDD.db` hasil backup |
| `docs/arsip/` | Berkas .md lama yang tidak mengikat (docs.md, Deskripsi.md, DESIGN.md, PRD.md bila ada) |
| `docs/snapshot/` | Tangkapan layar hasil eksekusi F4.5 (1506×808; bukan bagian fat-jar/paket) |
| `README.md` | Cara build/run, kredensial awal + peringatan wajib ganti, prosedur restore backup |

- `.gitignore` sejak F1.0: `target/`, `data/*.db`, `data/preferensi.properties`, `backup/`, `*.log`.
- AGENTS.md wajib di ROOT repositori agar otomatis dibaca agen koding; PLAN.md juga di root; folder `data/` dan `backup/` dibuat otomatis aplikasi saat pertama kali dibutuhkan.

---

## 6. Pengujian & Git

### 6.1 Strategi pengujian

- JUnit 5 (satu-satunya dependency tambahan); test DAO/service memakai SQLite `:memory:` atau berkas sementara dengan bootstrap skema yang sama dengan produksi.
- **Test wajib (angka patokan PLAN.md §3.3):** konversi dus→pcs & pembulatan (95.000 ÷ 24 = 395833 sen; subtotal baris DUS tetap 285.000); HPP moving average (248571 sen; harga naik bergeser rata-rata, bukan melompat); rekonsiliasi (300.000 + 1.045.000 - 45.000 = 1.300.000; fisik 1.288.000 → selisih kurang 12.000; catatan wajib bila selisih ≠ 0); anti-minus stok; guard PIN (void = PIN Pemilik, tutup = PIN Kasir); lockout 5×30 detik; **rollback transaksi** (kegagalan di tengah tidak meninggalkan perubahan); **foreign_keys ON** (detail dengan FK yatim ditolak); void lintas sesi tanpa hitung ganda; kerugian opname selalu positif (3 × 2.500 = 750.000 sen).
- Test UI: Fase 4 diuji lewat service layer + uji manual per layar mengikuti foto `ui-referensi/` (bukan unit test Swing).

### 6.2 Ambang batas cakupan (coverage)

- Alat coverage pihak ketiga tidak dipakai (plugin terkunci §1.3). **Ambang praktis wajib:**
  1. `mvn test` hijau dengan jumlah test > 0 (nol test = GAGAL).
  2. **Setiap kelas `service` dan `dao` punya minimal satu unit test.**
  3. Test rollback, anti-minus, dan FK yatim wajib ada dan lulus.
  4. Fase 4 memakai service layer sebagai pengganti test UI (test langsung ke DAO/DB hanya untuk DAO itu sendiri).

### 6.3 Git

- **Conventional Commits berbahasa Indonesia**: `feat(pos): ...`, `fix(hpp): ...`, `docs(plan): ...`, `chore(db): ...`; satu milestone = satu set commit berurutan.
- **Branch naming:** default kerja di `main`; bila perlu cabang per milestone: `feat/f<phase>-<nomor>-<topik>` (contoh `feat/f2-3-pembelian-hpp`) dan `fix/<topik>`; merge ke `main` hanya setelah Quality Gates §7 lulus.
- Setiap klaim "selesai" menyertakan hasil `mvn clean package` dan `mvn test`; tidak ada TODO/FIXME tertinggal pada commit tersebut.
- Dilarang commit `data/`, `backup/`, artefak build, atau berkas foto di luar `ui-referensi/`.

---

## 7. Quality Gates (syarat tugas dianggap selesai)

1. `mvn clean package` sukses tanpa warning baru.
2. `mvn test` hijau, jumlah test > 0, ambang coverage §6.2 terpenuhi.
3. Seluruh cek lint §2.4 menghasilkan kosong.
4. Pekerjaan = persis cakupan milestone aktif PLAN.md §3.1; baris statusnya diperbarui (status + tanggal penyelesaian); fase berikutnya tidak disentuh sebelum DoD fase berjalan terpenuhi.
5. Rubrik 4 syarat minimal terpelihara sesuai fase (PBKDF2; master CRUD+cari; commit/rollback; Model-DAO-View + PreparedStatement); validasi penuh di F4.5.
6. Milestone UI (Fase 4): tampilan/label/susunan menu meniru foto `ui-referensi/` terkait; label persis foto; tanpa kata "Pajak"; status printer nyata.
7. Skema DB sesuai PLAN.md §3.2; perubahan apa pun menuntut pembaruan PLAN.md pada commit yang sama.
8. Dua PRAGMA aktif di semua koneksi; semua operasi multi-tabel lewat `Tx.run`; EDT bersih.
9. Tanpa kebocoran data sensitif: tidak ada kredensial plaintext; `data/` dan `backup/` tidak ter-commit.
