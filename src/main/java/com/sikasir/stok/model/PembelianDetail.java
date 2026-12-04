package com.sikasir.stok.model;

/** Baris nota pembelian. rasioTerpakai di-snapshot agar perubahan rasio master tidak mengubah histori. */
public class PembelianDetail {
    private long id;
    private long pembelianId;
    private long produkId;
    private String satuan;           // DUS | PCS
    private Integer qtyDus;          // null untuk satuan PCS
    private Integer rasioTerpakai;   // snapshot pcs per dus saat nota dibuat
    private int qtyPcs;
    private Long hargaBeliPerDus;    // sen; null untuk satuan PCS
    private long hargaBeliPerPcs;    // sen (harga dus ÷ rasio, HALF_UP)
    private long diskon;             // sen
    private long subtotal;           // sen

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getPembelianId() { return pembelianId; }
    public void setPembelianId(long pembelianId) { this.pembelianId = pembelianId; }
    public long getProdukId() { return produkId; }
    public void setProdukId(long produkId) { this.produkId = produkId; }
    public String getSatuan() { return satuan; }
    public void setSatuan(String satuan) { this.satuan = satuan; }
    public Integer getQtyDus() { return qtyDus; }
    public void setQtyDus(Integer qtyDus) { this.qtyDus = qtyDus; }
    public Integer getRasioTerpakai() { return rasioTerpakai; }
    public void setRasioTerpakai(Integer rasioTerpakai) { this.rasioTerpakai = rasioTerpakai; }
    public int getQtyPcs() { return qtyPcs; }
    public void setQtyPcs(int qtyPcs) { this.qtyPcs = qtyPcs; }
    public Long getHargaBeliPerDus() { return hargaBeliPerDus; }
    public void setHargaBeliPerDus(Long hargaBeliPerDus) { this.hargaBeliPerDus = hargaBeliPerDus; }
    public long getHargaBeliPerPcs() { return hargaBeliPerPcs; }
    public void setHargaBeliPerPcs(long hargaBeliPerPcs) { this.hargaBeliPerPcs = hargaBeliPerPcs; }
    public long getDiskon() { return diskon; }
    public void setDiskon(long diskon) { this.diskon = diskon; }
    public long getSubtotal() { return subtotal; }
    public void setSubtotal(long subtotal) { this.subtotal = subtotal; }
}
