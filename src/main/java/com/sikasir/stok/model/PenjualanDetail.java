package com.sikasir.stok.model;

/** Baris transaksi POS. Menyimpan snapshot nama, harga, dan HPP saat transaksi terjadi. */
public class PenjualanDetail {
    private long id;
    private long penjualanId;
    private long produkId;
    private String namaProdukSnapshot;
    private int qtyPcs;
    private long hargaJualSatuan;    // sen
    private long subtotal;           // sen
    private long hppSatuanSnapshot;  // sen; laba historis tidak berubah saat HPP bergeser

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getPenjualanId() { return penjualanId; }
    public void setPenjualanId(long penjualanId) { this.penjualanId = penjualanId; }
    public long getProdukId() { return produkId; }
    public void setProdukId(long produkId) { this.produkId = produkId; }
    public String getNamaProdukSnapshot() { return namaProdukSnapshot; }
    public void setNamaProdukSnapshot(String namaProdukSnapshot) { this.namaProdukSnapshot = namaProdukSnapshot; }
    public int getQtyPcs() { return qtyPcs; }
    public void setQtyPcs(int qtyPcs) { this.qtyPcs = qtyPcs; }
    public long getHargaJualSatuan() { return hargaJualSatuan; }
    public void setHargaJualSatuan(long hargaJualSatuan) { this.hargaJualSatuan = hargaJualSatuan; }
    public long getSubtotal() { return subtotal; }
    public void setSubtotal(long subtotal) { this.subtotal = subtotal; }
    public long getHppSatuanSnapshot() { return hppSatuanSnapshot; }
    public void setHppSatuanSnapshot(long hppSatuanSnapshot) { this.hppSatuanSnapshot = hppSatuanSnapshot; }
}
