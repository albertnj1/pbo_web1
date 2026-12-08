package kasirkita.models;

import java.time.LocalDate;
import java.util.Map;
import kasirkita.interfaces.RepositoriKasir;

/**
 * Admin: mengelola menu, pengguna, dan melihat laporan.
 */
public class Admin extends User {

    public Admin(String userId, String nama, String username, String password) {
        super(userId, nama, username, password);
    }

    public Admin(String userId, String nama, String username, byte[] salt, byte[] passwordHash) {
        super(userId, nama, username, salt, passwordHash);
    }

    @Override
    public String getRole() {
        return "Admin";
    }

    @Override
    public String roleInfo() {
        return "Admin: Berwenang mengelola data menu, pengguna, dan laporan.";
    }

    public void tambahMenu(RepositoriKasir penyimpanan, Menu menu) {
        penyimpanan.tambahMenu(menu);
    }

    public void ubahHargaMenu(RepositoriKasir penyimpanan, String idMenu, double hargaBaru) {
        penyimpanan.cariMenu(idMenu).setHarga(hargaBaru);
        penyimpanan.simpanPerubahan();
    }

    public void hapusMenu(RepositoriKasir penyimpanan, String idMenu) {
        penyimpanan.hapusMenu(idMenu);
    }

    public void tambahUser(RepositoriKasir penyimpanan, User user) {
        penyimpanan.tambahUser(user);
    }

    public void hapusUser(RepositoriKasir penyimpanan, String userId) {
        if (this.userId.equals(userId)) {
            throw new IllegalArgumentException("Admin tidak dapat menghapus akunnya sendiri.");
        }
        penyimpanan.hapusUser(userId);
    }

    public Map<String, Object> lihatLaporan(RepositoriKasir penyimpanan) {
        return lihatLaporan(penyimpanan, null);
    }

    public Map<String, Object> lihatLaporan(RepositoriKasir penyimpanan, LocalDate tanggal) {
        return penyimpanan.getLaporan().rekapPenjualan(tanggal);
    }
}
