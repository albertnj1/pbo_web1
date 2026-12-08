package kasirkita.models;

import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * Enum metode pembayaran yang didukung sistem.
 */
public enum MetodePembayaran {
    CASH("Cash"),
    QRIS("QRIS"),
    TRANSFER("Transfer");

    private final String value;

    MetodePembayaran(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    /**
     * Ubah teks (mis. "cash", "QRIS") menjadi Enum MetodePembayaran.
     */
    public static MetodePembayaran dariTeks(String teks) {
        if (teks != null) {
            String bersih = teks.trim();
            for (MetodePembayaran metode : values()) {
                if (metode.value.equalsIgnoreCase(bersih)) {
                    return metode;
                }
            }
        }
        String pilihan = Arrays.stream(values())
            .map(MetodePembayaran::getValue)
            .collect(Collectors.joining(", "));
        throw new IllegalArgumentException(
            "Metode pembayaran '" + teks + "' tidak dikenal. Pilihan: " + pilihan + "."
        );
    }
}
