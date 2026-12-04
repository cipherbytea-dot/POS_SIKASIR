package com.sikasir.stok.db;

/** Galat lapisan database; penyebab teknis dibungkus agar tidak lolos sebagai SQLException mentah. */
public class DbException extends RuntimeException {

    public DbException(String pesan) {
        super(pesan);
    }

    public DbException(String pesan, Throwable penyebab) {
        super(pesan, penyebab);
    }
}
