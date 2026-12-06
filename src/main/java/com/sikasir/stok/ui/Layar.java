package com.sikasir.stok.ui;

/** Layar yang dapat memuat ulang datanya saat dibuka kembali dari sidebar / kartu Dashboard. */
public interface Layar {

    /** Muat ulang data di background; implementasi wajib memakai SwingWorker untuk akses DB. */
    void muatUlang();
}
