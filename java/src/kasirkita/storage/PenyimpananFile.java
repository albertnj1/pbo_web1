package kasirkita.storage;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import kasirkita.interfaces.RepositoriKasir;
import kasirkita.models.Admin;
import kasirkita.models.DetailPesanan;
import kasirkita.models.Kasir;
import kasirkita.models.Laporan;
import kasirkita.models.Makanan;
import kasirkita.models.Menu;
import kasirkita.models.MetodePembayaran;
import kasirkita.models.Minuman;
import kasirkita.models.Pembayaran;
import kasirkita.models.Pesanan;
import kasirkita.models.User;

/**
 * Implementasi RepositoriKasir yang menyimpan data secara permanen ke file lokal
 * di folder data/ (tanpa database eksternal/XAMPP).
 */
public class PenyimpananFile implements RepositoriKasir {
    private final Path dataDir;
    private final Map<String, Menu> menuMap = new LinkedHashMap<>();
    private final Map<String, User> usersMap = new LinkedHashMap<>();
    private final Map<String, Pesanan> pesananMap = new LinkedHashMap<>();
    private final Laporan laporan = new Laporan();
    private int noPesanan = 0;
    private int noPembayaran = 0;

    public PenyimpananFile() {
        this(Path.of("data"));
    }

    public PenyimpananFile(Path dataDir) {
        this.dataDir = dataDir.toAbsolutePath().normalize();
        muatSemua();
    }

    @Override
    public Laporan getLaporan() {
        return laporan;
    }

    @Override
    public synchronized void tambahMenu(Menu menu) {
        if (menuMap.containsKey(menu.getIdMenu())) {
            throw new IllegalArgumentException("ID menu '" + menu.getIdMenu() + "' sudah dipakai.");
        }
        menuMap.put(menu.getIdMenu(), menu);
        simpanPerubahan();
    }

    @Override
    public synchronized Menu cariMenu(String idMenu) {
        Menu menu = menuMap.get(idMenu);
        if (menu == null) {
            throw new IllegalArgumentException("Menu '" + idMenu + "' tidak ditemukan.");
        }
        return menu;
    }

    @Override
    public synchronized void hapusMenu(String idMenu) {
        cariMenu(idMenu);
        menuMap.remove(idMenu);
        simpanPerubahan();
    }

    @Override
    public synchronized List<Menu> daftarMenu() {
        return new ArrayList<>(menuMap.values());
    }

    @Override
    public synchronized List<Menu> daftarMenu(String kategori) {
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

    @Override
    public synchronized void tambahUser(User user) {
        for (User u : usersMap.values()) {
            if (u.getUsername().equals(user.getUsername())) {
                throw new IllegalArgumentException("Username '" + user.getUsername() + "' sudah dipakai.");
            }
        }
        if (usersMap.containsKey(user.getUserId())) {
            throw new IllegalArgumentException("ID user '" + user.getUserId() + "' sudah dipakai.");
        }
        usersMap.put(user.getUserId(), user);
        simpanPerubahan();
    }

    @Override
    public synchronized void hapusUser(String userId) {
        if (!usersMap.containsKey(userId)) {
            throw new IllegalArgumentException("User '" + userId + "' tidak ditemukan.");
        }
        usersMap.remove(userId);
        simpanPerubahan();
    }

    @Override
    public synchronized List<User> daftarUser() {
        return new ArrayList<>(usersMap.values());
    }

    @Override
    public synchronized User login(String username, String password) {
        for (User user : usersMap.values()) {
            if (user.getUsername().equals(username) && user.verifikasiLogin(password)) {
                return user;
            }
        }
        return null;
    }

    @Override
    public synchronized String buatIdPesanan() {
        noPesanan++;
        simpanPerubahan();
        return String.format("ORD-%03d", noPesanan);
    }

    @Override
    public synchronized String buatIdPembayaran() {
        noPembayaran++;
        simpanPerubahan();
        return String.format("PAY-%03d", noPembayaran);
    }

    @Override
    public synchronized void simpanPesanan(Pesanan pesanan) {
        pesananMap.put(pesanan.getIdPesanan(), pesanan);
        simpanPerubahan();
    }

    @Override
    public synchronized Pesanan cariPesanan(String idPesanan) {
        Pesanan pesanan = pesananMap.get(idPesanan);
        if (pesanan == null) {
            throw new IllegalArgumentException("Pesanan '" + idPesanan + "' tidak ditemukan.");
        }
        return pesanan;
    }

    @Override
    public synchronized List<Pesanan> daftarPesanan() {
        return new ArrayList<>(pesananMap.values());
    }

    @Override
    public synchronized List<Pesanan> daftarPesanan(String status) {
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

    @Override
    public synchronized void isiDataAwal() {
        if (usersMap.isEmpty()) {
            tambahUser(new Admin("U01", "Admin Warung", "admin", "admin123"));
            tambahUser(new Kasir("U02", "Kasir 1", "kasir", "kasir123"));
        }
        if (menuMap.isEmpty()) {
            tambahMenu(new Makanan("M01", "Ayam Goreng Sambal", 18000, "Pedas"));
            tambahMenu(new Makanan("M02", "Nasi Putih", 5000, "Tidak Pedas"));
            tambahMenu(new Makanan("M03", "Soto Ayam", 15000, "Sedang"));
            tambahMenu(new Minuman("D01", "Es Teh Manis", 4000, "Dingin"));
            tambahMenu(new Minuman("D02", "Teh Hangat", 3000, "Hangat"));
            tambahMenu(new Minuman("D03", "Es Jeruk", 6000, "Dingin"));
        }
    }

    @Override
    public synchronized void simpanPerubahan() {
        try {
            Files.createDirectories(dataDir);
            simpanMenu();
            simpanUsers();
            simpanPesananDanDetail();
            simpanPembayaran();
            simpanCounters();
        } catch (IOException e) {
            throw new IllegalStateException("Gagal menyimpan data ke folder " + dataDir, e);
        }
    }

    private void muatSemua() {
        if (!Files.exists(dataDir)) {
            return;
        }
        try {
            muatCounters();
            muatMenu();
            muatUsers();
            muatPesananDanDetail();
            muatPembayaran();
        } catch (IOException e) {
            throw new IllegalStateException("Gagal memuat data dari folder " + dataDir, e);
        }
    }

    private void simpanMenu() throws IOException {
        List<String> lines = new ArrayList<>();
        for (Menu m : menuMap.values()) {
            String atribut = (m instanceof Makanan mk) ? mk.getTingkatPedas() : ((Minuman) m).getSuhu();
            lines.add(String.join("\t",
                clean(m.getIdMenu()),
                clean(m.getKategori()),
                clean(m.getNama()),
                String.valueOf(m.getHarga()),
                clean(atribut),
                clean(m.getGambar())
            ));
        }
        Files.write(dataDir.resolve("menu.tsv"), lines, StandardCharsets.UTF_8);
    }

    private void muatMenu() throws IOException {
        Path file = dataDir.resolve("menu.tsv");
        if (!Files.exists(file)) return;
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            if (line.isBlank()) continue;
            String[] p = line.split("\t", -1);
            if (p.length < 5) continue;
            String gambar = p.length >= 6 ? p[5] : "";
            double harga = Double.parseDouble(p[3]);
            Menu m = "Makanan".equals(p[1])
                ? new Makanan(p[0], p[2], harga, p[4], gambar)
                : new Minuman(p[0], p[2], harga, p[4], gambar);
            menuMap.put(m.getIdMenu(), m);
        }
    }

    private void simpanUsers() throws IOException {
        Base64.Encoder enc = Base64.getEncoder();
        List<String> lines = new ArrayList<>();
        for (User u : usersMap.values()) {
            lines.add(String.join("\t",
                clean(u.getUserId()),
                clean(u.getRole()),
                clean(u.getNama()),
                clean(u.getUsername()),
                enc.encodeToString(u.getSalt()),
                enc.encodeToString(u.getPasswordHash())
            ));
        }
        Files.write(dataDir.resolve("users.tsv"), lines, StandardCharsets.UTF_8);
    }

    private void muatUsers() throws IOException {
        Path file = dataDir.resolve("users.tsv");
        if (!Files.exists(file)) return;
        Base64.Decoder dec = Base64.getDecoder();
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            if (line.isBlank()) continue;
            String[] p = line.split("\t", -1);
            if (p.length < 6) continue;
            byte[] salt = dec.decode(p[4]);
            byte[] hash = dec.decode(p[5]);
            User u = "Admin".equals(p[1])
                ? new Admin(p[0], p[2], p[3], salt, hash)
                : new Kasir(p[0], p[2], p[3], salt, hash);
            usersMap.put(u.getUserId(), u);
        }
    }

    private void simpanPesananDanDetail() throws IOException {
        List<String> pesananLines = new ArrayList<>();
        List<String> detailLines = new ArrayList<>();
        for (Pesanan p : pesananMap.values()) {
            pesananLines.add(String.join("\t",
                clean(p.getIdPesanan()),
                clean(p.getNamaPelanggan()),
                p.getWaktu().toString(),
                clean(p.getStatus())
            ));
            for (DetailPesanan d : p.getItems()) {
                detailLines.add(String.join("\t",
                    clean(p.getIdPesanan()),
                    clean(d.getMenu().getIdMenu()),
                    clean(d.getMenu().getKategori()),
                    clean(d.getMenu().getNama()),
                    String.valueOf(d.getJumlah()),
                    String.valueOf(d.getHargaSatuan())
                ));
            }
        }
        Files.write(dataDir.resolve("pesanan.tsv"), pesananLines, StandardCharsets.UTF_8);
        Files.write(dataDir.resolve("detail_pesanan.tsv"), detailLines, StandardCharsets.UTF_8);
    }

    private void muatPesananDanDetail() throws IOException {
        Path pesananFile = dataDir.resolve("pesanan.tsv");
        if (!Files.exists(pesananFile)) return;

        Map<String, List<DetailPesanan>> detailMap = new LinkedHashMap<>();
        Path detailFile = dataDir.resolve("detail_pesanan.tsv");
        if (Files.exists(detailFile)) {
            for (String line : Files.readAllLines(detailFile, StandardCharsets.UTF_8)) {
                if (line.isBlank()) continue;
                String[] d = line.split("\t", -1);
                if (d.length < 6) continue;
                String idPesanan = d[0];
                String idMenu = d[1];
                String kategori = d[2];
                String namaMenu = d[3];
                int jumlah = Integer.parseInt(d[4]);
                double hargaSatuan = Double.parseDouble(d[5]);
                Menu menu = menuMap.get(idMenu);
                if (menu == null) {
                    menu = "Makanan".equals(kategori)
                        ? new Makanan(idMenu, namaMenu, hargaSatuan)
                        : new Minuman(idMenu, namaMenu, hargaSatuan);
                }
                detailMap.computeIfAbsent(idPesanan, k -> new ArrayList<>())
                    .add(DetailPesanan.pulihkan(menu, jumlah, hargaSatuan));
            }
        }

        for (String line : Files.readAllLines(pesananFile, StandardCharsets.UTF_8)) {
            if (line.isBlank()) continue;
            String[] p = line.split("\t", -1);
            if (p.length < 4) continue;
            List<DetailPesanan> items = detailMap.getOrDefault(p[0], List.of());
            Pesanan pesanan = Pesanan.pulihkan(
                p[0], p[1], LocalDateTime.parse(p[2]), p[3], items
            );
            pesananMap.put(pesanan.getIdPesanan(), pesanan);
        }
    }

    private void simpanPembayaran() throws IOException {
        List<String> lines = new ArrayList<>();
        for (Pembayaran b : laporan.getSemuaTransaksi()) {
            lines.add(String.join("\t",
                clean(b.getIdPembayaran()),
                clean(b.getPesanan().getIdPesanan()),
                clean(b.getMetode().getValue()),
                String.valueOf(b.getJumlahBayar()),
                String.valueOf(b.getKembalian()),
                String.valueOf(b.getTotalTagihan()),
                b.getWaktu() != null ? b.getWaktu().toString() : "",
                String.valueOf(b.isBerhasil())
            ));
        }
        Files.write(dataDir.resolve("pembayaran.tsv"), lines, StandardCharsets.UTF_8);
    }

    private void muatPembayaran() throws IOException {
        Path file = dataDir.resolve("pembayaran.tsv");
        if (!Files.exists(file)) return;
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            if (line.isBlank()) continue;
            String[] p = line.split("\t", -1);
            if (p.length < 8) continue;
            Pesanan pesanan = pesananMap.get(p[1]);
            if (pesanan == null) continue;
            LocalDateTime waktu = p[6].isEmpty() ? null : LocalDateTime.parse(p[6]);
            Pembayaran b = Pembayaran.pulihkan(
                p[0],
                pesanan,
                MetodePembayaran.dariTeks(p[2]),
                Double.parseDouble(p[3]),
                Double.parseDouble(p[4]),
                Double.parseDouble(p[5]),
                waktu,
                Boolean.parseBoolean(p[7])
            );
            if (b.isBerhasil()) {
                laporan.catatTransaksi(b);
            }
        }
    }

    private void simpanCounters() throws IOException {
        String content = noPesanan + "\n" + noPembayaran + "\n";
        Files.writeString(dataDir.resolve("counters.txt"), content, StandardCharsets.UTF_8);
    }

    private void muatCounters() throws IOException {
        Path file = dataDir.resolve("counters.txt");
        if (!Files.exists(file)) return;
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        if (lines.size() >= 2) {
            noPesanan = Integer.parseInt(lines.get(0).trim());
            noPembayaran = Integer.parseInt(lines.get(1).trim());
        }
    }

    private static String clean(String s) {
        if (s == null) return "";
        return s.replace("\t", " ").replace("\r", "").replace("\n", " ");
    }
}
