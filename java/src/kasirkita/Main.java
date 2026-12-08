package kasirkita;

import java.util.Locale;
import java.util.Map;
import kasirkita.interfaces.MenuInfo;
import kasirkita.interfaces.RepositoriKasir;
import kasirkita.models.Admin;
import kasirkita.models.Kasir;
import kasirkita.models.Minuman;
import kasirkita.models.Pembayaran;
import kasirkita.models.Pesanan;
import kasirkita.storage.Penyimpanan;

/**
 * Demo alur lengkap tanpa web (padanan test_cli.py).
 */
public class Main {
    public static void main(String[] args) {
        System.out.println("--- DEMO CLASS OOP KASIR (JAVA) ---");

        RepositoriKasir db = new Penyimpanan();
        db.isiDataAwal();

        // Polymorphism via interface MenuInfo: satu perintah, hasil beda per subclass
        System.out.println("\n[Menu]");
        for (MenuInfo m : db.daftarMenu()) {
            System.out.println("  " + m.tampilkanInfo());
        }

        // Login + role
        Admin admin = (Admin) db.login("admin", "admin123");
        Kasir kasir = (Kasir) db.login("kasir", "kasir123");
        System.out.println("\n[Role]");
        System.out.println("  " + admin.roleInfo());
        System.out.println("  " + kasir.roleInfo());

        // Admin kelola menu
        admin.tambahMenu(db, new Minuman("D04", "Kopi Hitam", 5000, "Panas"));
        admin.ubahHargaMenu(db, "D04", 6000);

        // Kasir catat pesanan
        Pesanan order = kasir.buatPesanan(db, "Pelanggan 1");
        order.tambahItem(db.cariMenu("M01"), 2); // 36.000
        order.tambahItem(db.cariMenu("D01"), 2); // 8.000
        System.out.printf(
            Locale.US,
            "%n[Pesanan %s] Total: Rp%,.0f  Status: %s%n",
            order.getIdPesanan(), order.hitungTotal(), order.getStatus()
        );

        // Pembayaran
        Pembayaran bayar = kasir.prosesPembayaran(db, order, "Cash", 50000.0);
        System.out.printf(
            Locale.US,
            "Metode: %s | Dibayar: Rp%,.0f | Kembalian: Rp%,.0f%n",
            bayar.getMetode().getValue(), bayar.getJumlahBayar(), bayar.getKembalian()
        );
        System.out.println("Status sekarang: " + order.getStatus());

        // Laporan
        System.out.println("\n[Laporan]");
        Map<String, Object> rekap = admin.lihatLaporan(db);
        for (Map.Entry<String, Object> entry : rekap.entrySet()) {
            System.out.println("  " + entry.getKey() + ": " + entry.getValue());
        }
        System.out.println("\n--- SELESAI ---");
    }
}
