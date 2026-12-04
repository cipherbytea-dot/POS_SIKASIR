package com.sikasir.stok.model;

/** Pengguna aplikasi: peran KASIR (PIN 6 digit) atau PEMILIK (password + PIN). POJO murni. */
public class User {
    private long id;
    private String username;
    private String namaLengkap;
    private String role; // KASIR | PEMILIK
    private String passwordHash; // null untuk KASIR
    private String pinHash;
    private boolean aktif;
    private String dibuatPada;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getNamaLengkap() { return namaLengkap; }
    public void setNamaLengkap(String namaLengkap) { this.namaLengkap = namaLengkap; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getPinHash() { return pinHash; }
    public void setPinHash(String pinHash) { this.pinHash = pinHash; }
    public boolean isAktif() { return aktif; }
    public void setAktif(boolean aktif) { this.aktif = aktif; }
    public String getDibuatPada() { return dibuatPada; }
    public void setDibuatPada(String dibuatPada) { this.dibuatPada = dibuatPada; }
}
