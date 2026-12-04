package com.sikasir.stok.model;

/** Transaksi POS. Void = status VOID (bukan hapus). Uang dalam sen. POJO murni. */
public class Penjualan {
    private long id;
    private long userId;
    private long sesiId;
    private String waktu;            // YYYY-MM-DD HH:MM:SS
    private long total;              // sen
    private long bayarTunai;         // sen
    private long kembalian;          // sen
    private String metodeBayar;      // default TUNAI
    private String status;           // LUNAS | VOID
    private Long voidOlehUserId;
    private String voidAlasan;
    private String voidPada;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }
    public long getSesiId() { return sesiId; }
    public void setSesiId(long sesiId) { this.sesiId = sesiId; }
    public String getWaktu() { return waktu; }
    public void setWaktu(String waktu) { this.waktu = waktu; }
    public long getTotal() { return total; }
    public void setTotal(long total) { this.total = total; }
    public long getBayarTunai() { return bayarTunai; }
    public void setBayarTunai(long bayarTunai) { this.bayarTunai = bayarTunai; }
    public long getKembalian() { return kembalian; }
    public void setKembalian(long kembalian) { this.kembalian = kembalian; }
    public String getMetodeBayar() { return metodeBayar; }
    public void setMetodeBayar(String metodeBayar) { this.metodeBayar = metodeBayar; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Long getVoidOlehUserId() { return voidOlehUserId; }
    public void setVoidOlehUserId(Long voidOlehUserId) { this.voidOlehUserId = voidOlehUserId; }
    public String getVoidAlasan() { return voidAlasan; }
    public void setVoidAlasan(String voidAlasan) { this.voidAlasan = voidAlasan; }
    public String getVoidPada() { return voidPada; }
    public void setVoidPada(String voidPada) { this.voidPada = voidPada; }
}
