package com.sikasir.stok.model;

/** Kategori produk untuk pengelompokan kartu POS. POJO murni. */
public class Kategori {
    private long id;
    private String nama;
    private String warnaHex;
    private int urutan;
    private boolean aktif;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getNama() { return nama; }
    public void setNama(String nama) { this.nama = nama; }
    public String getWarnaHex() { return warnaHex; }
    public void setWarnaHex(String warnaHex) { this.warnaHex = warnaHex; }
    public int getUrutan() { return urutan; }
    public void setUrutan(int urutan) { this.urutan = urutan; }
    public boolean isAktif() { return aktif; }
    public void setAktif(boolean aktif) { this.aktif = aktif; }
}
