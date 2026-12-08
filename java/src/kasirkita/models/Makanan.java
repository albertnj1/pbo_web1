package kasirkita.models;

import java.util.List;
import java.util.Locale;

/**
 * Representasi menu makanan dengan atribut tingkat pedas.
 */
public class Makanan extends Menu {
    public static final List<String> TINGKAT_PEDAS = List.of("Tidak Pedas", "Sedang", "Pedas");

    private String tingkatPedas;

    public Makanan(String idMenu, String nama, double harga) {
        this(idMenu, nama, harga, "Sedang");
    }

    public Makanan(String idMenu, String nama, double harga, String tingkatPedas) {
        this(idMenu, nama, harga, tingkatPedas, "");
    }

    public Makanan(String idMenu, String nama, double harga, String tingkatPedas, String gambar) {
        super(idMenu, nama, harga, gambar);
        setTingkatPedas(tingkatPedas);
    }

    public String getTingkatPedas() {
        return tingkatPedas;
    }

    public void setTingkatPedas(String nilai) {
        if (nilai == null || !TINGKAT_PEDAS.contains(nilai)) {
            throw new IllegalArgumentException(
                "Tingkat pedas harus salah satu dari " + TINGKAT_PEDAS + "."
            );
        }
        this.tingkatPedas = nilai;
    }

    @Override
    public String getKategori() {
        return "Makanan";
    }

    @Override
    public String tampilkanInfo() {
        return String.format(
            Locale.US,
            "[Makanan] %s (Pedas: %s) - Rp%,.0f",
            getNama(), tingkatPedas, getHarga()
        );
    }
}
