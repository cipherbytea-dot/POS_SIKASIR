package com.sikasir.stok.model;

/** Nota pembelian (kulakan) dari grosir. Uang dalam sen. POJO murni. */
public class Pembelian {
    private long id;
    private long supplierId;
    private long userId;
    private String tanggal;          // YYYY-MM-DD
    private String nomorNota;        // nomor fisik grosir, wajib
    private String metodeBayar;      // default TUNAI
    private long totalBayar;         // sen
    private String catatan;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getSupplierId() { return supplierId; }
    public void setSupplierId(long supplierId) { this.supplierId = supplierId; }
    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }
    public String getTanggal() { return tanggal; }
    public void setTanggal(String tanggal) { this.tanggal = tanggal; }
    public String getNomorNota() { return nomorNota; }
    public void setNomorNota(String nomorNota) { this.nomorNota = nomorNota; }
    public String getMetodeBayar() { return metodeBayar; }
    public void setMetodeBayar(String metodeBayar) { this.metodeBayar = metodeBayar; }
    public long getTotalBayar() { return totalBayar; }
    public void setTotalBayar(long totalBayar) { this.totalBayar = totalBayar; }
    public String getCatatan() { return catatan; }
    public void setCatatan(String catatan) { this.catatan = catatan; }
}
