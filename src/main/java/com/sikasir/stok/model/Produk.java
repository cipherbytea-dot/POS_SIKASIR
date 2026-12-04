package com.sikasir.stok.model;

/** Produk ritel. stokPcs adalah satu-satunya sumber stok; uang dalam sen. POJO murni. */
public class Produk {
    private long id;
    private String nama;
    private long kategoriId;
    private long hargaJual;          // sen
    private int stokPcs;
    private Integer rasioKonversi;   // pcs per dus; null = tidak dijual per dus
    private long hppTerkini;         // sen
    private int stokMinimum;
    private String tanggalExpired;   // YYYY-MM-DD, diisi MANUAL; null bila tidak ada
    private String barcode;          // opsional
    private boolean aktif;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getNama() { return nama; }
    public void setNama(String nama) { this.nama = nama; }
    public long getKategoriId() { return kategoriId; }
    public void setKategoriId(long kategoriId) { this.kategoriId = kategoriId; }
    public long getHargaJual() { return hargaJual; }
    public void setHargaJual(long hargaJual) { this.hargaJual = hargaJual; }
    public int getStokPcs() { return stokPcs; }
    public void setStokPcs(int stokPcs) { this.stokPcs = stokPcs; }
    public Integer getRasioKonversi() { return rasioKonversi; }
    public void setRasioKonversi(Integer rasioKonversi) { this.rasioKonversi = rasioKonversi; }
    public long getHppTerkini() { return hppTerkini; }
    public void setHppTerkini(long hppTerkini) { this.hppTerkini = hppTerkini; }
    public int getStokMinimum() { return stokMinimum; }
    public void setStokMinimum(int stokMinimum) { this.stokMinimum = stokMinimum; }
    public String getTanggalExpired() { return tanggalExpired; }
    public void setTanggalExpired(String tanggalExpired) { this.tanggalExpired = tanggalExpired; }
    public String getBarcode() { return barcode; }
    public void setBarcode(String barcode) { this.barcode = barcode; }
    public boolean isAktif() { return aktif; }
    public void setAktif(boolean aktif) { this.aktif = aktif; }
}
