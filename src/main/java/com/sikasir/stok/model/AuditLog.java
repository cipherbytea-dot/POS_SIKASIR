package com.sikasir.stok.model;

/** Audit trail append-only. Dilarang UPDATE/DELETE pada tabel audit_log. */
public class AuditLog {
    private long id;
    private String waktu;               // YYYY-MM-DD HH:MM:SS
    private Long userId;
    private String aksi;                // LOGIN_GAGAL, VOID_PENJUALAN, STOCK_OPNAME, EDIT_MASTER, BACKUP
    private String entitas;
    private Long entitasId;
    private String detail;              // JSON

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getWaktu() { return waktu; }
    public void setWaktu(String waktu) { this.waktu = waktu; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getAksi() { return aksi; }
    public void setAksi(String aksi) { this.aksi = aksi; }
    public String getEntitas() { return entitas; }
    public void setEntitas(String entitas) { this.entitas = entitas; }
    public Long getEntitasId() { return entitasId; }
    public void setEntitasId(Long entitasId) { this.entitasId = entitasId; }
    public String getDetail() { return detail; }
    public void setDetail(String detail) { this.detail = detail; }
}
