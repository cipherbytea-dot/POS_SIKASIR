package com.sikasir.stok.service;

/** Galat lapisan service dengan pesan yang layak ditampilkan ke pengguna (Bahasa Indonesia). */
public class ServiceException extends RuntimeException {

    public ServiceException(String pesan) {
        super(pesan);
    }

    public ServiceException(String pesan, Throwable penyebab) {
        super(pesan, penyebab);
    }
}
