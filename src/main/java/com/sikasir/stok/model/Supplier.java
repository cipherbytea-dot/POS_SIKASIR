package com.sikasir.stok.model;

/** Supplier/grosir untuk pembelian stok. POJO murni. */
public class Supplier {
    private long id;
    private String nama;
    private String kontakTelepon;
    private String alamat;
    private String catatan;
    private boolean aktif;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getNama() { return nama; }
    public void setNama(String nama) { this.nama = nama; }
    public String getKontakTelepon() { return kontakTelepon; }
    public void setKontakTelepon(String kontakTelepon) { this.kontakTelepon = kontakTelepon; }
    public String getAlamat() { return alamat; }
    public void setAlamat(String alamat) { this.alamat = alamat; }
    public String getCatatan() { return catatan; }
    public void setCatatan(String catatan) { this.catatan = catatan; }
    public boolean isAktif() { return aktif; }
    public void setAktif(boolean aktif) { this.aktif = aktif; }
}
