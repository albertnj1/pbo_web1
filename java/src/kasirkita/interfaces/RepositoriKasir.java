package kasirkita.interfaces;

import java.util.List;
import kasirkita.models.Laporan;
import kasirkita.models.Menu;
import kasirkita.models.Pesanan;
import kasirkita.models.User;

/**
 * Interface kontrak penyimpanan data aplikasi kasir.
 * Implementasi dapat diganti (memori, file, database) tanpa mengubah class
 * lain.
 */
public interface RepositoriKasir {
    Laporan getLaporan();

    // --- Menu ---
    void tambahMenu(Menu menu);

    Menu cariMenu(String idMenu);

    void hapusMenu(String idMenu);

    List<Menu> daftarMenu();

    List<Menu> daftarMenu(String kategori);

    // --- User ---
    void tambahUser(User user);

    void hapusUser(String userId);

    List<User> daftarUser();

    User login(String username, String password);

    // --- Pesanan & Pembayaran ---
    String buatIdPesanan();

    String buatIdPembayaran();

    void simpanPesanan(Pesanan pesanan);

    Pesanan cariPesanan(String idPesanan);

    List<Pesanan> daftarPesanan();

    List<Pesanan> daftarPesanan(String status);

    void isiDataAwal();

    /**
     * Menyimpan perubahan pada objek yang sudah ada (mis. item pesanan, harga menu,
     * laporan).
     */
    default void simpanPerubahan() {
    }
}
