package kasirkita.storage;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import kasirkita.interfaces.RepositoriKasir;
import kasirkita.models.Admin;
import kasirkita.models.Kasir;
import kasirkita.models.Laporan;
import kasirkita.models.Makanan;
import kasirkita.models.Menu;
import kasirkita.models.Minuman;
import kasirkita.models.Pesanan;
import kasirkita.models.User;

/**
 * Implementasi in-memory dari RepositoriKasir.
 * Data hilang saat aplikasi berhenti; dapat diganti ke SQL/JSON tanpa mengubah class lain.
 */
public class Penyimpanan implements RepositoriKasir {
    private final Map<String, Menu> menuMap = new LinkedHashMap<>();
    private final Map<String, User> usersMap = new LinkedHashMap<>();
    private final Map<String, Pesanan> pesananMap = new LinkedHashMap<>();
    private final Laporan laporan = new Laporan();
    private int noPesanan = 0;
    private int noPembayaran = 0;

    @Override
    public Laporan getLaporan() {
        return laporan;
    }

    // --- Menu ---
    @Override
    public void tambahMenu(Menu menu) {
        if (menuMap.containsKey(menu.getIdMenu())) {
            throw new IllegalArgumentException("ID menu '" + menu.getIdMenu() + "' sudah dipakai.");
        }
        menuMap.put(menu.getIdMenu(), menu);
    }

    @Override
    public Menu cariMenu(String idMenu) {
        Menu menu = menuMap.get(idMenu);
        if (menu == null) {
            throw new IllegalArgumentException("Menu '" + idMenu + "' tidak ditemukan.");
        }
        return menu;
    }

    @Override
    public void hapusMenu(String idMenu) {
        cariMenu(idMenu);
        menuMap.remove(idMenu);
    }

    @Override
    public List<Menu> daftarMenu() {
        return new ArrayList<>(menuMap.values());
    }

    @Override
    public List<Menu> daftarMenu(String kategori) {
        if (kategori == null) {
            return daftarMenu();
        }
        List<Menu> hasil = new ArrayList<>();
        for (Menu m : menuMap.values()) {
            if (m.getKategori().equals(kategori)) {
                hasil.add(m);
            }
        }
        return hasil;
    }

    // --- User ---
    @Override
    public void tambahUser(User user) {
        for (User u : usersMap.values()) {
            if (u.getUsername().equals(user.getUsername())) {
                throw new IllegalArgumentException("Username '" + user.getUsername() + "' sudah dipakai.");
            }
        }
        if (usersMap.containsKey(user.getUserId())) {
            throw new IllegalArgumentException("ID user '" + user.getUserId() + "' sudah dipakai.");
        }
        usersMap.put(user.getUserId(), user);
    }

    @Override
    public void hapusUser(String userId) {
        if (!usersMap.containsKey(userId)) {
            throw new IllegalArgumentException("User '" + userId + "' tidak ditemukan.");
        }
        usersMap.remove(userId);
    }

    @Override
    public List<User> daftarUser() {
        return new ArrayList<>(usersMap.values());
    }

    @Override
    public User login(String username, String password) {
        for (User user : usersMap.values()) {
            if (user.getUsername().equals(username) && user.verifikasiLogin(password)) {
                return user;
            }
        }
        return null;
    }

    // --- Pesanan & Pembayaran ---
    @Override
    public String buatIdPesanan() {
        noPesanan++;
        return String.format("ORD-%03d", noPesanan);
    }

    @Override
    public String buatIdPembayaran() {
        noPembayaran++;
        return String.format("PAY-%03d", noPembayaran);
    }

    @Override
    public void simpanPesanan(Pesanan pesanan) {
        pesananMap.put(pesanan.getIdPesanan(), pesanan);
    }

    @Override
    public Pesanan cariPesanan(String idPesanan) {
        Pesanan pesanan = pesananMap.get(idPesanan);
        if (pesanan == null) {
            throw new IllegalArgumentException("Pesanan '" + idPesanan + "' tidak ditemukan.");
        }
        return pesanan;
    }

    @Override
    public List<Pesanan> daftarPesanan() {
        return new ArrayList<>(pesananMap.values());
    }

    @Override
    public List<Pesanan> daftarPesanan(String status) {
        if (status == null) {
            return daftarPesanan();
        }
        List<Pesanan> hasil = new ArrayList<>();
        for (Pesanan p : pesananMap.values()) {
            if (p.getStatus().equals(status)) {
                hasil.add(p);
            }
        }
        return hasil;
    }

    // --- Data awal untuk demo ---
    @Override
    public void isiDataAwal() {
        tambahUser(new Admin("U01", "Admin Warung", "admin", "admin123"));
        tambahUser(new Kasir("U02", "Kasir 1", "kasir", "kasir123"));
        tambahMenu(new Makanan("M01", "Ayam Goreng Sambal", 18000, "Pedas"));
        tambahMenu(new Makanan("M02", "Nasi Putih", 5000, "Tidak Pedas"));
        tambahMenu(new Makanan("M03", "Soto Ayam", 15000, "Sedang"));
        tambahMenu(new Minuman("D01", "Es Teh Manis", 4000, "Dingin"));
        tambahMenu(new Minuman("D02", "Teh Hangat", 3000, "Hangat"));
        tambahMenu(new Minuman("D03", "Es Jeruk", 6000, "Dingin"));
    }
}
