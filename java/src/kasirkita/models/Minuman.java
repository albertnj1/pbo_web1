package kasirkita.models;

import java.util.List;
import java.util.Locale;

/**
 * Representasi menu minuman dengan atribut suhu penyajian.
 */
public class Minuman extends Menu {
    public static final List<String> SUHU = List.of("Dingin", "Hangat", "Panas");

    private String suhu;

    public Minuman(String idMenu, String nama, double harga) {
        this(idMenu, nama, harga, "Dingin");
    }

    public Minuman(String idMenu, String nama, double harga, String suhu) {
        this(idMenu, nama, harga, suhu, "");
    }

    public Minuman(String idMenu, String nama, double harga, String suhu, String gambar) {
        super(idMenu, nama, harga, gambar);
        setSuhu(suhu);
    }

    public String getSuhu() {
        return suhu;
    }

    public void setSuhu(String nilai) {
        if (nilai == null || !SUHU.contains(nilai)) {
            throw new IllegalArgumentException("Suhu harus salah satu dari " + SUHU + ".");
        }
        this.suhu = nilai;
    }

    @Override
    public String getKategori() {
        return "Minuman";
    }

    @Override
    public String tampilkanInfo() {
        return String.format(
            Locale.US,
            "[Minuman] %s (%s) - Rp%,.0f",
            getNama(), suhu, getHarga()
        );
    }
}
