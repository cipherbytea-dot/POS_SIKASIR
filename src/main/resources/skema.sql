-- SIKASIR-STOK — Skema database (SQLite)
-- Aturan: uang = INTEGER sen (tanpa REAL); waktu = TEXT ISO-8601;
-- tanggal murni = YYYY-MM-DD; FK ON DELETE RESTRICT (efektif dengan PRAGMA foreign_keys=ON).
-- PRAGMA sengaja TIDAK ditaruh di berkas ini — hanya di db.Koneksi (satu tempat).

CREATE TABLE IF NOT EXISTS users (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    username        TEXT NOT NULL UNIQUE,
    nama_lengkap    TEXT NOT NULL,
    role            TEXT NOT NULL CHECK (role IN ('KASIR', 'PEMILIK')),
    password_hash   TEXT,                       -- wajib untuk PEMILIK; KASIR NULL
    pin_hash        TEXT NOT NULL,              -- PIN 6 digit (kasir; pemilik = konfirmasi aksi sensitif)
    aktif           INTEGER NOT NULL DEFAULT 1,
    dibuat_pada     TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS kategori_produk (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    nama            TEXT NOT NULL UNIQUE,
    warna_hex       TEXT,
    urutan          INTEGER NOT NULL DEFAULT 0,
    aktif           INTEGER NOT NULL DEFAULT 1
);

CREATE TABLE IF NOT EXISTS produk (
    id               INTEGER PRIMARY KEY AUTOINCREMENT,
    nama             TEXT NOT NULL,
    kategori_id      INTEGER NOT NULL REFERENCES kategori_produk(id) ON DELETE RESTRICT,
    harga_jual       INTEGER NOT NULL CHECK (harga_jual >= 0),   -- sen
    stok_pcs         INTEGER NOT NULL DEFAULT 0 CHECK (stok_pcs >= 0),
    rasio_konversi   INTEGER CHECK (rasio_konversi IS NULL OR rasio_konversi >= 1), -- pcs per dus
    hpp_terkini      INTEGER NOT NULL DEFAULT 0 CHECK (hpp_terkini >= 0),   -- sen
    stok_minimum     INTEGER NOT NULL DEFAULT 10 CHECK (stok_minimum >= 0),
    tanggal_expired  TEXT,                                       -- YYYY-MM-DD, diisi MANUAL
    barcode          TEXT,
    aktif            INTEGER NOT NULL DEFAULT 1
);

CREATE TABLE IF NOT EXISTS supplier (
    id               INTEGER PRIMARY KEY AUTOINCREMENT,
    nama             TEXT NOT NULL,
    kontak_telepon   TEXT,
    alamat           TEXT,
    catatan          TEXT,
    aktif            INTEGER NOT NULL DEFAULT 1
);

CREATE TABLE IF NOT EXISTS sesi_kasir (
    id                      INTEGER PRIMARY KEY AUTOINCREMENT,
    dibuka_oleh_user_id     INTEGER NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    mulai                   TEXT NOT NULL,
    selesai                 TEXT,
    modal_awal              INTEGER NOT NULL DEFAULT 0 CHECK (modal_awal >= 0),  -- sen
    pengeluaran             INTEGER NOT NULL DEFAULT 0 CHECK (pengeluaran >= 0), -- sen
    pengeluaran_catatan     TEXT,
    penyesuaian_void        INTEGER NOT NULL DEFAULT 0 CHECK (penyesuaian_void >= 0),  -- sen; void lintas sesi
    uang_fisik              INTEGER CHECK (uang_fisik IS NULL OR uang_fisik >= 0), -- sen; NULL selama AKTIF
    selisih                 INTEGER,                              -- sen; NULL selama AKTIF
    catatan_selisih         TEXT,                                 -- wajib bila selisih <> 0
    ditutup_oleh_user_id    INTEGER REFERENCES users(id) ON DELETE RESTRICT,
    status                  TEXT NOT NULL DEFAULT 'AKTIF' CHECK (status IN ('AKTIF', 'TUTUP'))
);

CREATE TABLE IF NOT EXISTS pembelian (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    supplier_id     INTEGER NOT NULL REFERENCES supplier(id) ON DELETE RESTRICT,
    user_id         INTEGER NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    tanggal         TEXT NOT NULL,                                -- YYYY-MM-DD
    nomor_nota      TEXT NOT NULL,                                -- nomor fisik grosir
    metode_bayar    TEXT NOT NULL DEFAULT 'TUNAI',
    total_bayar     INTEGER NOT NULL DEFAULT 0 CHECK (total_bayar >= 0),  -- sen
    catatan         TEXT
);

CREATE TABLE IF NOT EXISTS pembelian_detail (
    id                  INTEGER PRIMARY KEY AUTOINCREMENT,
    pembelian_id        INTEGER NOT NULL REFERENCES pembelian(id) ON DELETE RESTRICT,
    produk_id           INTEGER NOT NULL REFERENCES produk(id) ON DELETE RESTRICT,
    satuan              TEXT NOT NULL CHECK (satuan IN ('DUS', 'PCS')),
    qty_dus             INTEGER,
    rasio_terpakai      INTEGER,                                   -- snapshot rasio saat nota dibuat
    qty_pcs             INTEGER NOT NULL CHECK (qty_pcs > 0),
    harga_beli_per_dus  INTEGER CHECK (harga_beli_per_dus IS NULL OR harga_beli_per_dus >= 0),  -- sen; NULL untuk PCS
    harga_beli_per_pcs  INTEGER NOT NULL CHECK (harga_beli_per_pcs >= 0),  -- sen
    diskon              INTEGER NOT NULL DEFAULT 0 CHECK (diskon >= 0),     -- sen
    subtotal            INTEGER NOT NULL CHECK (subtotal >= 0)      -- sen
);

CREATE TABLE IF NOT EXISTS penjualan (
    id                  INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id             INTEGER NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    sesi_id             INTEGER NOT NULL REFERENCES sesi_kasir(id) ON DELETE RESTRICT,
    waktu               TEXT NOT NULL,                              -- YYYY-MM-DD HH:MM:SS
    total               INTEGER NOT NULL CHECK (total >= 0),        -- sen
    bayar_tunai         INTEGER NOT NULL CHECK (bayar_tunai >= 0),  -- sen
    kembalian           INTEGER NOT NULL CHECK (kembalian >= 0),    -- sen
    metode_bayar        TEXT NOT NULL DEFAULT 'TUNAI',
    status              TEXT NOT NULL DEFAULT 'LUNAS' CHECK (status IN ('LUNAS', 'VOID')),
    void_oleh_user_id   INTEGER REFERENCES users(id) ON DELETE RESTRICT,
    void_alasan         TEXT,
    void_pada           TEXT
);

CREATE TABLE IF NOT EXISTS penjualan_detail (
    id                   INTEGER PRIMARY KEY AUTOINCREMENT,
    penjualan_id         INTEGER NOT NULL REFERENCES penjualan(id) ON DELETE RESTRICT,
    produk_id            INTEGER NOT NULL REFERENCES produk(id) ON DELETE RESTRICT,
    nama_produk_snapshot TEXT NOT NULL,
    qty_pcs              INTEGER NOT NULL CHECK (qty_pcs > 0),
    harga_jual_satuan    INTEGER NOT NULL CHECK (harga_jual_satuan >= 0),  -- sen
    subtotal             INTEGER NOT NULL CHECK (subtotal >= 0),     -- sen
    hpp_satuan_snapshot  INTEGER NOT NULL CHECK (hpp_satuan_snapshot >= 0)  -- sen; beku saat transaksi
);

CREATE TABLE IF NOT EXISTS audit_log (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    waktu       TEXT NOT NULL,                                      -- YYYY-MM-DD HH:MM:SS
    user_id     INTEGER REFERENCES users(id) ON DELETE RESTRICT,
    aksi        TEXT NOT NULL,                                      -- LOGIN_GAGAL, VOID_PENJUALAN, STOCK_OPNAME, EDIT_MASTER, BACKUP
    entitas     TEXT,
    entitas_id  INTEGER,
    detail      TEXT                                                -- JSON
);

CREATE INDEX IF NOT EXISTS idx_penjualan_waktu ON penjualan(waktu);
CREATE INDEX IF NOT EXISTS idx_penjualan_detail_penjualan ON penjualan_detail(penjualan_id);
CREATE INDEX IF NOT EXISTS idx_penjualan_detail_produk ON penjualan_detail(produk_id);
CREATE INDEX IF NOT EXISTS idx_pembelian_tanggal ON pembelian(tanggal);
CREATE INDEX IF NOT EXISTS idx_pembelian_detail_pembelian ON pembelian_detail(pembelian_id);
CREATE INDEX IF NOT EXISTS idx_produk_kategori ON produk(kategori_id);
CREATE INDEX IF NOT EXISTS idx_sesi_kasir_status ON sesi_kasir(status);
-- Satu laci bersama: maksimal SATU sesi AKTIF di seluruh terminal
CREATE UNIQUE INDEX IF NOT EXISTS idx_sesi_kasir_satu_aktif ON sesi_kasir(status) WHERE status = 'AKTIF';
