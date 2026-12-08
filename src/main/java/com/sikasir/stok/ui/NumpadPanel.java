package com.sikasir.stok.ui;

import java.awt.Font;
import java.awt.GridLayout;
import java.util.function.Consumer;

import javax.swing.JPanel;

/** Numpad 3x4 untuk input uang fisik Tutup Kasir; tombol terakhir = hapus satu digit. */
public class NumpadPanel extends JPanel {

    /** Kunci hapus; pemanggil mengosongkan/memotong digit terakhir. */
    public static final String HAPUS = "HAPUS";

    public NumpadPanel(Consumer<String> saatTekan) {
        super(new GridLayout(4, 3, Tema.skala(10), Tema.skala(11)));
        setOpaque(false);
        String[] kunci = {"7", "8", "9", "4", "5", "6", "1", "2", "3", "00", "0", HAPUS};
        for (String k : kunci) {
            TombolBulat tombol = HAPUS.equals(k)
                    ? new TombolBulat("", Ikon.HAPUS.ikon(16, Tema.TEKS), Tema.PERMUKAAN, Tema.TEKS,
                            Tema.GARIS, 9, 54, 13f, 0f)
                    : new TombolBulat(k, null, Tema.PERMUKAAN, Tema.TEKS, Tema.GARIS, 9, 54, 13f, 0f);
            tombol.addActionListener(e -> saatTekan.accept(k));
            add(tombol);
        }
    }

    /** Nama huruf tombol "00" memakai ukuran sama; disediakan agar layar dapat menyesuaikan tema. */
    public static Font hurufTombol() {
        return Tema.huruf(Font.BOLD, 13f);
    }
}
