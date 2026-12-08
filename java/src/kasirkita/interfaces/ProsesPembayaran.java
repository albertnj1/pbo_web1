package kasirkita.interfaces;

/**
 * Interface untuk entitas yang memproses transaksi pembayaran.
 */
public interface ProsesPembayaran {
    boolean prosesTransaksi();

    boolean isBerhasil();
}
