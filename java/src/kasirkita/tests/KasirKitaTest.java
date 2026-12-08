package kasirkita.tests;

import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import kasirkita.interfaces.Autentikasi;
import kasirkita.interfaces.MenuInfo;
import kasirkita.interfaces.ProsesPembayaran;
import kasirkita.interfaces.RepositoriKasir;
import kasirkita.models.Admin;
import kasirkita.models.Kasir;
import kasirkita.models.Laporan;
import kasirkita.models.Makanan;
import kasirkita.models.Menu;
import kasirkita.models.MetodePembayaran;
import kasirkita.models.Minuman;
import kasirkita.models.Pembayaran;
import kasirkita.models.Pesanan;
import kasirkita.models.User;
import kasirkita.storage.Penyimpanan;
import kasirkita.storage.PenyimpananFile;

/**
 * Unit test mandiri (tanpa library eksternal) yang memverifikasi semua perilaku OOP,
 * interface, validasi, pesanan, pembayaran, dan laporan.
 */
public class KasirKitaTest {
    private static int passed = 0;

    private static void assertTrue(boolean cond, String msg) {
        if (!cond) {
            throw new AssertionError("ASSERTION FAILED: " + msg);
        }
    }

    private static void assertEquals(Object expected, Object actual, String msg) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(msg + " | expected=" + expected + ", actual=" + actual);
        }
    }

    private static void assertThrows(Class<? extends Throwable> exType, Runnable block, String msg) {
        try {
            block.run();
        } catch (Throwable t) {
            if (exType.isInstance(t)) {
                return;
            }
            throw new AssertionError(msg + " | wrong exception: " + t.getClass().getName(), t);
        }
        throw new AssertionError(msg + " | expected " + exType.getSimpleName() + " but nothing thrown");
    }

    private static void run(String name, Runnable test) {
        test.run();
        passed++;
        System.out.println("[PASS] " + name);
    }

    public static void main(String[] args) {
        // --- Menu & Interface ---
        run("Menu abstrak dan implementasi interface MenuInfo", () -> {
            assertTrue(Modifier.isAbstract(Menu.class.getModifiers()), "Menu harus abstract");
            assertTrue(MenuInfo.class.isAssignableFrom(Menu.class), "Menu harus implement MenuInfo");
        });

        run("Polymorphism tampilkanInfo", () -> {
            MenuInfo m = new Makanan("M1", "Nasi", 5000);
            MenuInfo d = new Minuman("D1", "Teh", 3000);
            assertTrue(m.tampilkanInfo().contains("[Makanan]"), "Info makanan");
            assertTrue(d.tampilkanInfo().contains("[Minuman]"), "Info minuman");
        });

        run("Harga tidak valid ditolak", () -> {
            assertThrows(IllegalArgumentException.class, () -> new Makanan("M1", "Nasi", -1), "Harga negatif");
            assertThrows(IllegalArgumentException.class, () -> new Makanan("M1", "Nasi", 0), "Harga nol");
        });

        run("Harga private bisa diubah lewat setter", () -> {
            Makanan m = new Makanan("M1", "Nasi", 5000);
            m.setHarga(6000);
            assertEquals(6000.0, m.getHarga(), "Harga baru");
            assertThrows(IllegalArgumentException.class, () -> m.setHarga(-5), "Setter negatif");
        });

        run("Tingkat pedas dan suhu tervalidasi", () -> {
            assertThrows(IllegalArgumentException.class, () -> new Makanan("M1", "Nasi", 5000, "Super Pedas"), "Pedas invalid");
            assertThrows(IllegalArgumentException.class, () -> new Minuman("D1", "Teh", 3000, "Beku"), "Suhu invalid");
        });

        // --- Pesanan ---
        run("Pesanan hitung total dan gabung item sama", () -> {
            Makanan m = new Makanan("M1", "Ayam", 18000, "Pedas");
            Minuman d = new Minuman("D1", "Es Teh", 4000);
            Pesanan p = new Pesanan("ORD-001", "Budi");
            p.tambahItem(m, 2);
            p.tambahItem(d, 1);
            p.tambahItem(d, 1);
            assertEquals(44000.0, p.hitungTotal(), "Total pesanan");
            assertEquals(2, p.getItems().size(), "Jumlah baris item");
            assertEquals(2, p.getItems().get(1).getJumlah(), "Jumlah item tergabung");
        });

        run("Jumlah nol ditolak dan getItems adalah salinan", () -> {
            Makanan m = new Makanan("M1", "Ayam", 18000, "Pedas");
            Pesanan p = new Pesanan("ORD-001", "Budi");
            assertThrows(IllegalArgumentException.class, () -> p.tambahItem(m, 0), "Jumlah 0");
            p.tambahItem(m, 1);
            p.getItems().clear();
            assertEquals(1, p.getItems().size(), "List asli tetap terlindungi");
        });

        run("Hapus item dan snapshot harga menu", () -> {
            Makanan m = new Makanan("M1", "Ayam", 18000, "Pedas");
            Pesanan p = new Pesanan("ORD-001", "Budi");
            p.tambahItem(m, 1);
            m.setHarga(99000);
            assertEquals(18000.0, p.hitungTotal(), "Snapshot harga");
            p.hapusItem("M1");
            assertTrue(p.isKosong(), "Pesanan kosong");
            assertThrows(IllegalArgumentException.class, () -> p.hapusItem("M1"), "Hapus item tidak ada");
        });

        run("Pesanan lunas tidak bisa diubah", () -> {
            Makanan m = new Makanan("M1", "Ayam", 18000, "Pedas");
            Minuman d = new Minuman("D1", "Es Teh", 4000);
            Pesanan p = new Pesanan("ORD-001", "Budi");
            p.tambahItem(m, 1);
            new Pembayaran("PAY-1", p, "Cash", 20000.0).prosesTransaksi();
            assertThrows(IllegalArgumentException.class, () -> p.tambahItem(d, 1), "Ubah pesanan lunas");
        });

        // --- Pembayaran ---
        run("Pembayaran Cash cukup, kurang, dan QRIS", () -> {
            assertTrue(ProsesPembayaran.class.isAssignableFrom(Pembayaran.class), "Implement ProsesPembayaran");
            Pesanan p1 = new Pesanan("ORD-1", "Budi");
            p1.tambahItem(new Makanan("M1", "Ayam", 18000, "Pedas"), 2);
            Pembayaran b1 = new Pembayaran("PAY-1", p1, "Cash", 50000.0);
            assertTrue(b1.prosesTransaksi(), "Cash cukup");
            assertEquals(14000.0, b1.getKembalian(), "Kembalian");
            assertEquals(Pesanan.STATUS_LUNAS, p1.getStatus(), "Status lunas");

            Pesanan p2 = new Pesanan("ORD-2", "Ani");
            p2.tambahItem(new Makanan("M1", "Ayam", 18000, "Pedas"), 2);
            Pembayaran b2 = new Pembayaran("PAY-2", p2, "Cash", 10000.0);
            assertTrue(!b2.prosesTransaksi(), "Cash kurang");
            assertEquals(Pesanan.STATUS_BELUM_BAYAR, p2.getStatus(), "Status belum bayar");

            Pesanan p3 = new Pesanan("ORD-3", "Cici");
            p3.tambahItem(new Makanan("M1", "Ayam", 18000, "Pedas"), 2);
            Pembayaran b3 = new Pembayaran("PAY-3", p3, "  qris ", null);
            assertTrue(b3.prosesTransaksi(), "QRIS pas");
            assertEquals(0.0, b3.getKembalian(), "Kembalian QRIS 0");
            assertEquals(MetodePembayaran.QRIS, b3.getMetode(), "Metode QRIS case-insensitive");
        });

        run("Metode tidak dikenal, bayar dua kali, pesanan kosong", () -> {
            Pesanan p = new Pesanan("ORD-1", "Budi");
            p.tambahItem(new Makanan("M1", "Ayam", 18000, "Pedas"), 1);
            assertThrows(IllegalArgumentException.class, () -> new Pembayaran("PAY-1", p, "Kartu Kredit", 50000.0), "Metode invalid");
            new Pembayaran("PAY-1", p, "Cash", 20000.0).prosesTransaksi();
            assertThrows(IllegalArgumentException.class, () -> new Pembayaran("PAY-2", p, "Cash", 20000.0).prosesTransaksi(), "Bayar 2x");
            assertThrows(IllegalArgumentException.class, () -> new Pembayaran("PAY-3", new Pesanan("ORD-2", "Ani"), "Cash", 1000.0).prosesTransaksi(), "Pesanan kosong");
        });

        // --- User & Repositori ---
        run("User abstrak, implement Autentikasi, login, dan kelola menu/user", () -> {
            assertTrue(Modifier.isAbstract(User.class.getModifiers()), "User harus abstract");
            assertTrue(Autentikasi.class.isAssignableFrom(User.class), "User implement Autentikasi");
            RepositoriKasir db = new Penyimpanan();
            db.isiDataAwal();

            Admin admin = (Admin) db.login("admin", "admin123");
            Kasir kasir = (Kasir) db.login("kasir", "kasir123");
            assertTrue(admin != null && kasir != null, "Login berhasil");
            assertEquals(null, db.login("admin", "salah"), "Password salah");
            assertEquals(null, db.login("tidakada", "x"), "User tidak ada");
            assertEquals("Admin", admin.getRole(), "Role Admin");
            assertEquals("Kasir", kasir.getRole(), "Role Kasir");
            assertTrue(!admin.roleInfo().equals(kasir.roleInfo()), "Role info berbeda");

            admin.tambahMenu(db, new Minuman("D9", "Kopi", 5000, "Panas"));
            admin.ubahHargaMenu(db, "D9", 7000);
            assertEquals(7000.0, db.cariMenu("D9").getHarga(), "Harga diubah");
            assertThrows(IllegalArgumentException.class, () -> admin.tambahMenu(db, new Minuman("D9", "Kopi 2", 5000)), "ID kembar");
            admin.hapusMenu(db, "D9");
            assertThrows(IllegalArgumentException.class, () -> db.cariMenu("D9"), "Menu sudah dihapus");

            admin.tambahUser(db, new Kasir("U03", "Kasir 2", "kasir2", "pw"));
            admin.hapusUser(db, "U03");
            assertThrows(IllegalArgumentException.class, () -> admin.hapusUser(db, admin.getUserId()), "Admin hapus diri sendiri");
        });

        // --- Laporan ---
        run("Alur penuh, rekap penjualan, dan transaksi gagal tidak tercatat", () -> {
            RepositoriKasir db = new Penyimpanan();
            db.isiDataAwal();
            Admin admin = (Admin) db.login("admin", "admin123");
            Kasir kasir = (Kasir) db.login("kasir", "kasir123");

            Pesanan p1 = kasir.buatPesanan(db, "A");
            p1.tambahItem(db.cariMenu("M01"), 2);
            p1.tambahItem(db.cariMenu("D01"), 2);
            kasir.prosesPembayaran(db, p1, "Cash", 50000.0);

            Pesanan p2 = kasir.buatPesanan(db, "B");
            p2.tambahItem(db.cariMenu("D01"), 3);
            kasir.prosesPembayaran(db, p2, "QRIS");

            Map<String, Object> r = admin.lihatLaporan(db);
            assertEquals(2, r.get("jumlah_transaksi"), "Jumlah transaksi");
            assertEquals(56000.0, r.get("total_pendapatan"), "Total pendapatan");
            @SuppressWarnings("unchecked")
            Map<String, Double> perMetode = (Map<String, Double>) r.get("per_metode");
            assertEquals(44000.0, perMetode.get("Cash"), "Pendapatan Cash");
            assertEquals(12000.0, perMetode.get("QRIS"), "Pendapatan QRIS");
            @SuppressWarnings("unchecked")
            List<Laporan.MenuTerlaris> terlaris = (List<Laporan.MenuTerlaris>) r.get("menu_terlaris");
            assertEquals("Es Teh Manis", terlaris.get(0).namaMenu(), "Menu terlaris");
            assertEquals(5, terlaris.get(0).jumlahTerjual(), "Jumlah terlaris");
            assertEquals(0, db.getLaporan().jumlahTransaksi(LocalDate.of(2000, 1, 1)), "Filter tanggal kosong");

            Pesanan p3 = kasir.buatPesanan(db, "C");
            p3.tambahItem(db.cariMenu("M01"), 1);
            assertThrows(IllegalArgumentException.class, () -> kasir.prosesPembayaran(db, p3, "Cash", 1000.0), "Uang kurang");
            assertEquals(2, db.getLaporan().jumlahTransaksi(), "Transaksi gagal tidak tercatat");

            Pesanan p4 = new Pesanan("O", "A");
            p4.tambahItem(new Makanan("M", "x", 1000), 1);
            assertThrows(IllegalArgumentException.class, () -> new Laporan().catatTransaksi(new Pembayaran("P", p4, "Cash", 1.0)), "Catat transaksi gagal");
        });

        run("PenyimpananFile menyimpan dan memuat ulang data permanen", () -> {
            Path tempDir = null;
            try {
                tempDir = Files.createTempDirectory("kasirkita_test_");
                RepositoriKasir db1 = new PenyimpananFile(tempDir);
                db1.isiDataAwal();
                Admin admin1 = (Admin) db1.login("admin", "admin123");
                Kasir kasir1 = (Kasir) db1.login("kasir", "kasir123");
                admin1.tambahMenu(db1, new Makanan("M99", "Bakso", 12000, "Pedas", "/images/bakso.jpg"));
                admin1.ubahHargaMenu(db1, "M99", 14000);
                Pesanan p = kasir1.buatPesanan(db1, "Dina");
                p.tambahItem(db1.cariMenu("M99"), 2);
                db1.simpanPerubahan();
                kasir1.prosesPembayaran(db1, p, "QRIS");

                // Muat ulang dari disk di instance baru
                RepositoriKasir db2 = new PenyimpananFile(tempDir);
                db2.isiDataAwal();
                assertTrue(db2.login("admin", "admin123") instanceof Admin, "Admin termuat");
                assertEquals(14000.0, db2.cariMenu("M99").getHarga(), "Harga menu terbaru termuat");
                assertEquals("/images/bakso.jpg", db2.cariMenu("M99").getGambar(), "Gambar menu termuat");
                assertEquals(1, db2.getLaporan().jumlahTransaksi(), "Transaksi termuat");
                assertEquals(28000.0, db2.getLaporan().hitungTotalPendapatan(), "Total pendapatan termuat");
            } catch (Exception e) {
                throw new RuntimeException(e);
            } finally {
                if (tempDir != null) {
                    try (var walk = Files.walk(tempDir)) {
                        walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                            try { Files.deleteIfExists(path); } catch (Exception ignored) {}
                        });
                    } catch (Exception ignored) {}
                }
            }
        });

        System.out.println("\nSemua " + passed + " test berhasil dijalankan!");
    }
}
