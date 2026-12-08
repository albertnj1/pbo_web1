package kasirkita.models;

import java.util.Locale;
import kasirkita.interfaces.RepositoriKasir;

/**
 * Kasir: mencatat pesanan dan memproses pembayaran.
 */
public class Kasir extends User {

    public Kasir(String userId, String nama, String username, String password) {
        super(userId, nama, username, password);
    }

    public Kasir(String userId, String nama, String username, byte[] salt, byte[] passwordHash) {
        super(userId, nama, username, salt, passwordHash);
    }

    @Override
    public String getRole() {
        return "Kasir";
    }

    @Override
    public String roleInfo() {
        return "Kasir: Berwenang melayani pesanan dan transaksi pembayaran.";
    }

    public Pesanan buatPesanan(RepositoriKasir penyimpanan, String namaPelanggan) {
        Pesanan pesanan = new Pesanan(penyimpanan.buatIdPesanan(), namaPelanggan);
        penyimpanan.simpanPesanan(pesanan);
        return pesanan;
    }

    public Pembayaran prosesPembayaran(RepositoriKasir penyimpanan, Pesanan pesanan, String metode) {
        return prosesPembayaran(penyimpanan, pesanan, metode, null);
    }

    public Pembayaran prosesPembayaran(
            RepositoriKasir penyimpanan,
            Pesanan pesanan,
            String metode,
            Double jumlahBayar) {
        return prosesPembayaran(penyimpanan, pesanan, MetodePembayaran.dariTeks(metode), jumlahBayar);
    }

    public Pembayaran prosesPembayaran(
            RepositoriKasir penyimpanan,
            Pesanan pesanan,
            MetodePembayaran metode,
            Double jumlahBayar) {
        Pembayaran pembayaran = new Pembayaran(
                penyimpanan.buatIdPembayaran(), pesanan, metode, jumlahBayar);
        if (!pembayaran.prosesTransaksi()) {
            throw new IllegalArgumentException(String.format(
                    Locale.US,
                    "Uang kurang. Total Rp%,.0f, dibayar Rp%,.0f.",
                    pesanan.hitungTotal(),
                    pembayaran.getJumlahBayar()));
        }
        penyimpanan.getLaporan().catatTransaksi(pembayaran);
        penyimpanan.simpanPerubahan();
        return pembayaran;
    }
}
