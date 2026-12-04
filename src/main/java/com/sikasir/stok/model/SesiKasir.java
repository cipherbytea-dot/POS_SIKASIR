package com.sikasir.stok.model;

/**
 * Sesi kas (satu laci bersama). Maksimal satu sesi AKTIF per terminal.
 * Sesi TUTUP bersifat beku: angka tidak pernah dihitung ulang. Uang dalam sen.
 */
public class SesiKasir {
    private long id;
    private long dibukaOlehUserId;
    private String mulai;               // YYYY-MM-DD HH:MM:SS
    private String selesai;             // null selama AKTIF
    private long modalAwal;             // sen
    private long pengeluaran;           // sen
    private String pengeluaranCatatan;
    private long penyesuaianVoid;       // sen; dari void lintas sesi
    private Long uangFisik;             // sen; null selama AKTIF
    private Long selisih;               // sen; null selama AKTIF
    private String catatanSelisih;      // wajib bila selisih != 0
    private Long ditutupOlehUserId;
    private String status;              // AKTIF | TUTUP

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getDibukaOlehUserId() { return dibukaOlehUserId; }
    public void setDibukaOlehUserId(long dibukaOlehUserId) { this.dibukaOlehUserId = dibukaOlehUserId; }
    public String getMulai() { return mulai; }
    public void setMulai(String mulai) { this.mulai = mulai; }
    public String getSelesai() { return selesai; }
    public void setSelesai(String selesai) { this.selesai = selesai; }
    public long getModalAwal() { return modalAwal; }
    public void setModalAwal(long modalAwal) { this.modalAwal = modalAwal; }
    public long getPengeluaran() { return pengeluaran; }
    public void setPengeluaran(long pengeluaran) { this.pengeluaran = pengeluaran; }
    public String getPengeluaranCatatan() { return pengeluaranCatatan; }
    public void setPengeluaranCatatan(String pengeluaranCatatan) { this.pengeluaranCatatan = pengeluaranCatatan; }
    public long getPenyesuaianVoid() { return penyesuaianVoid; }
    public void setPenyesuaianVoid(long penyesuaianVoid) { this.penyesuaianVoid = penyesuaianVoid; }
    public Long getUangFisik() { return uangFisik; }
    public void setUangFisik(Long uangFisik) { this.uangFisik = uangFisik; }
    public Long getSelisih() { return selisih; }
    public void setSelisih(Long selisih) { this.selisih = selisih; }
    public String getCatatanSelisih() { return catatanSelisih; }
    public void setCatatanSelisih(String catatanSelisih) { this.catatanSelisih = catatanSelisih; }
    public Long getDitutupOlehUserId() { return ditutupOlehUserId; }
    public void setDitutupOlehUserId(Long ditutupOlehUserId) { this.ditutupOlehUserId = ditutupOlehUserId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
