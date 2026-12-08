package kasirkita;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import kasirkita.interfaces.RepositoriKasir;
import kasirkita.models.DetailPesanan;
import kasirkita.models.Kasir;
import kasirkita.models.Laporan;
import kasirkita.models.Makanan;
import kasirkita.models.Menu;
import kasirkita.models.Minuman;
import kasirkita.models.Pembayaran;
import kasirkita.models.Pesanan;
import kasirkita.storage.Penyimpanan;

/**
 * Web server HTTP bawaan JDK (tanpa XAMPP/library eksternal) untuk menjalankan
 * sistem KasirKita di browser pada http://localhost:8080.
 */
public class WebServer {
    private static final int PORT = 8080;
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final RepositoriKasir db;
    private final Kasir kasir;
    private Pesanan pesananAktif;
    private String flashMessage = "";
    private String flashType = "";

    public WebServer() {
        this.db = new Penyimpanan();
        this.db.isiDataAwal();
        this.kasir = (Kasir) db.login("kasir", "kasir123");
    }

    private synchronized Pesanan pastikanPesanan() {
        if (pesananAktif == null || Pesanan.STATUS_LUNAS.equals(pesananAktif.getStatus())) {
            pesananAktif = kasir.buatPesanan(db, "Pelanggan Umum");
        }
        return pesananAktif;
    }

    private synchronized void setFlash(String message, String type) {
        this.flashMessage = message;
        this.flashType = type;
    }

    private synchronized String[] consumeFlash() {
        String[] res = new String[] { flashMessage, flashType };
        flashMessage = "";
        flashType = "";
        return res;
    }

    public void start() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);
        server.createContext("/", this::handleIndex);
        server.createContext("/pesanan/pelanggan", this::handleUbahPelanggan);
        server.createContext("/tambah-item", this::handleTambahItem);
        server.createContext("/hapus-item", this::handleHapusItem);
        server.createContext("/menu/tambah", this::handleTambahMenu);
        server.createContext("/bayar", this::handleBayar);
        server.createContext("/laporan", this::handleLaporan);
        server.setExecutor(null);
        server.start();
        System.out.println("Server KasirKita (Java) berjalan di http://localhost:" + PORT);
        System.out.println("Tekan Ctrl+C di terminal untuk menghentikan server.");
    }

    private void handleIndex(HttpExchange ex) throws IOException {
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendRedirect(ex, "/");
            return;
        }
        Pesanan pesanan = pastikanPesanan();
        String[] flash = consumeFlash();

        StringBuilder sb = new StringBuilder();
        sb.append(htmlHeader("KasirKita - Kasir"));
        sb.append(renderNav("/"));

        if (!flash[0].isEmpty()) {
            sb.append("<div class='alert ").append(esc(flash[1])).append("'>")
              .append(esc(flash[0])).append("</div>");
        }

        sb.append("<div class='grid'>");

        // Kolom Kiri: Daftar Menu & Tambah Menu
        sb.append("<div class='card'>");
        sb.append("<h2>Daftar Menu</h2>");
        sb.append("<table><thead><tr><th>ID</th><th>Info Menu</th><th>Tambah ke Pesanan</th></tr></thead><tbody>");
        for (Menu m : db.daftarMenu()) {
            sb.append("<tr>")
              .append("<td><code>").append(esc(m.getIdMenu())).append("</code></td>")
              .append("<td>").append(esc(m.tampilkanInfo())).append("</td>")
              .append("<td>")
              .append("<form method='post' action='/tambah-item' class='inline'>")
              .append("<input type='hidden' name='id_menu' value='").append(esc(m.getIdMenu())).append("'>")
              .append("<input type='number' name='jumlah' value='1' min='1' style='width:64px'>")
              .append("<button type='submit'>+ Tambah</button>")
              .append("</form></td>")
              .append("</tr>");
        }
        sb.append("</tbody></table>");

        sb.append("<h3 style='margin-top:20px'>Tambah Menu Baru</h3>");
        sb.append("<form method='post' action='/menu/tambah' class='stack'>")
          .append("<div class='row'>")
          .append("<input type='text' name='id_menu' placeholder='ID (mis. M04)' required>")
          .append("<input type='text' name='nama' placeholder='Nama Menu' required>")
          .append("<input type='number' name='harga' placeholder='Harga' min='1' required>")
          .append("</div>")
          .append("<div class='row'>")
          .append("<select name='kategori'>")
          .append("<option value='Makanan'>Makanan</option>")
          .append("<option value='Minuman'>Minuman</option>")
          .append("</select>")
          .append("<select name='tingkat_pedas'>")
          .append("<option value='Tidak Pedas'>Pedas: Tidak Pedas</option>")
          .append("<option value='Sedang' selected>Pedas: Sedang</option>")
          .append("<option value='Pedas'>Pedas: Pedas</option>")
          .append("</select>")
          .append("<select name='suhu'>")
          .append("<option value='Dingin' selected>Suhu: Dingin</option>")
          .append("<option value='Hangat'>Suhu: Hangat</option>")
          .append("<option value='Panas'>Suhu: Panas</option>")
          .append("</select>")
          .append("<button type='submit'>Simpan Menu</button>")
          .append("</div></form>");
        sb.append("</div>");

        // Kolom Kanan: Pesanan Aktif & Pembayaran
        sb.append("<div class='card'>");
        sb.append("<h2>Pesanan Aktif: ").append(esc(pesanan.getIdPesanan())).append("</h2>");
        sb.append("<p class='muted'>Kasir: ").append(esc(kasir.getNama()))
          .append(" | Status: <strong>").append(esc(pesanan.getStatus())).append("</strong></p>");

        sb.append("<form method='post' action='/pesanan/pelanggan' class='inline' style='margin-bottom:12px'>")
          .append("<input type='text' name='nama_pelanggan' value='").append(esc(pesanan.getNamaPelanggan())).append("' required>")
          .append("<button type='submit'>Ubah Pelanggan</button>")
          .append("</form>");

        List<DetailPesanan> items = pesanan.getItems();
        if (items.isEmpty()) {
            sb.append("<p class='muted'>Belum ada item dalam pesanan.</p>");
        } else {
            sb.append("<table><thead><tr><th>Menu</th><th>Qty</th><th>Harga</th><th>Subtotal</th><th></th></tr></thead><tbody>");
            for (DetailPesanan item : items) {
                sb.append("<tr>")
                  .append("<td>").append(esc(item.getMenu().getNama())).append("</td>")
                  .append("<td>").append(item.getJumlah()).append("</td>")
                  .append("<td>").append(rupiah(item.getHargaSatuan())).append("</td>")
                  .append("<td>").append(rupiah(item.hitungSubtotal())).append("</td>")
                  .append("<td><form method='post' action='/hapus-item' class='inline'>")
                  .append("<input type='hidden' name='id_menu' value='").append(esc(item.getMenu().getIdMenu())).append("'>")
                  .append("<button type='submit' class='danger'>Hapus</button>")
                  .append("</form></td>")
                  .append("</tr>");
            }
            sb.append("</tbody></table>");
        }

        sb.append("<div class='total-box'>Total Tagihan: <strong>")
          .append(rupiah(pesanan.hitungTotal())).append("</strong></div>");

        sb.append("<h3>Proses Pembayaran</h3>");
        sb.append("<form method='post' action='/bayar' class='stack'>")
          .append("<div class='row'>")
          .append("<select name='metode'>")
          .append("<option value='Cash'>Cash</option>")
          .append("<option value='QRIS'>QRIS</option>")
          .append("<option value='Transfer'>Transfer</option>")
          .append("</select>")
          .append("<input type='number' name='jumlah_bayar' placeholder='Jumlah Bayar (untuk Cash)' min='0'>")
          .append("<button type='submit' class='success'>Bayar Sekarang</button>")
          .append("</div></form>");
        sb.append("</div>");

        sb.append("</div>");
        sb.append(htmlFooter());
        sendHtml(ex, 200, sb.toString());
    }

    private void handleUbahPelanggan(HttpExchange ex) throws IOException {
        if ("POST".equalsIgnoreCase(ex.getRequestMethod())) {
            Map<String, String> form = parseForm(ex);
            Pesanan pesanan = pastikanPesanan();
            String nama = form.getOrDefault("nama_pelanggan", "").trim();
            if (pesanan.isKosong() && !nama.isEmpty()) {
                pesanan.setNamaPelanggan(nama);
                setFlash("Nama pelanggan diperbarui.", "success");
            } else if (nama.isEmpty()) {
                setFlash("Nama pelanggan wajib diisi.", "danger");
            } else {
                setFlash("Nama pelanggan hanya dapat diubah sebelum menambahkan item.", "warning");
            }
        }
        sendRedirect(ex, "/");
    }

    private void handleTambahItem(HttpExchange ex) throws IOException {
        if ("POST".equalsIgnoreCase(ex.getRequestMethod())) {
            Map<String, String> form = parseForm(ex);
            try {
                Pesanan pesanan = pastikanPesanan();
                Menu menu = db.cariMenu(form.getOrDefault("id_menu", ""));
                int jumlah = Integer.parseInt(form.getOrDefault("jumlah", "1"));
                pesanan.tambahItem(menu, jumlah);
                setFlash(menu.getNama() + " ditambahkan ke pesanan.", "success");
            } catch (IllegalArgumentException e) {
                setFlash(e.getMessage(), "danger");
            }
        }
        sendRedirect(ex, "/");
    }

    private void handleHapusItem(HttpExchange ex) throws IOException {
        if ("POST".equalsIgnoreCase(ex.getRequestMethod())) {
            Map<String, String> form = parseForm(ex);
            try {
                pastikanPesanan().hapusItem(form.getOrDefault("id_menu", ""));
                setFlash("Item dihapus dari pesanan.", "success");
            } catch (IllegalArgumentException e) {
                setFlash(e.getMessage(), "danger");
            }
        }
        sendRedirect(ex, "/");
    }

    private void handleTambahMenu(HttpExchange ex) throws IOException {
        if ("POST".equalsIgnoreCase(ex.getRequestMethod())) {
            Map<String, String> form = parseForm(ex);
            try {
                String kategori = form.getOrDefault("kategori", "");
                String idMenu = form.getOrDefault("id_menu", "");
                String nama = form.getOrDefault("nama", "");
                double harga = Double.parseDouble(form.getOrDefault("harga", "0"));

                Menu data;
                if ("Makanan".equals(kategori)) {
                    data = new Makanan(idMenu, nama, harga, form.getOrDefault("tingkat_pedas", "Sedang"));
                } else if ("Minuman".equals(kategori)) {
                    data = new Minuman(idMenu, nama, harga, form.getOrDefault("suhu", "Dingin"));
                } else {
                    throw new IllegalArgumentException("Pilih kategori makanan atau minuman.");
                }
                db.tambahMenu(data);
                setFlash("Menu " + data.getNama() + " berhasil ditambahkan.", "success");
            } catch (IllegalArgumentException e) {
                setFlash(e.getMessage(), "danger");
            }
        }
        sendRedirect(ex, "/");
    }

    private void handleBayar(HttpExchange ex) throws IOException {
        if ("POST".equalsIgnoreCase(ex.getRequestMethod())) {
            Map<String, String> form = parseForm(ex);
            try {
                String rawBayar = form.getOrDefault("jumlah_bayar", "").trim();
                Double jumlahBayar = rawBayar.isEmpty() ? null : Double.parseDouble(rawBayar);
                Pembayaran pembayaran = kasir.prosesPembayaran(
                    db, pastikanPesanan(), form.getOrDefault("metode", ""), jumlahBayar
                );
                setFlash(
                    String.format(
                        Locale.US,
                        "Pembayaran %s berhasil. Total %s; kembalian %s.",
                        pembayaran.getIdPembayaran(),
                        rupiah(pembayaran.getTotalTagihan()),
                        rupiah(pembayaran.getKembalian())
                    ),
                    "success"
                );
            } catch (IllegalArgumentException e) {
                setFlash(e.getMessage(), "danger");
            }
        }
        sendRedirect(ex, "/");
    }

    private void handleLaporan(HttpExchange ex) throws IOException {
        Map<String, String> query = parseQuery(ex.getRequestURI().getRawQuery());
        String rawDate = query.getOrDefault("tanggal", "").trim();
        LocalDate tanggal = null;
        if (!rawDate.isEmpty()) {
            try {
                tanggal = LocalDate.parse(rawDate);
            } catch (DateTimeParseException e) {
                setFlash("Format tanggal tidak valid.", "danger");
            }
        }

        String[] flash = consumeFlash();
        Map<String, Object> rekap = db.getLaporan().rekapPenjualan(tanggal);
        List<Pembayaran> transaksi = db.getLaporan().getSemuaTransaksi();
        if (tanggal != null) {
            LocalDate filterDate = tanggal;
            transaksi = transaksi.stream()
                .filter(p -> p.getWaktu() != null && p.getWaktu().toLocalDate().equals(filterDate))
                .toList();
        }

        StringBuilder sb = new StringBuilder();
        sb.append(htmlHeader("KasirKita - Laporan"));
        sb.append(renderNav("/laporan"));

        if (!flash[0].isEmpty()) {
            sb.append("<div class='alert ").append(esc(flash[1])).append("'>")
              .append(esc(flash[0])).append("</div>");
        }

        sb.append("<div class='card' style='margin-bottom:16px'>");
        sb.append("<h2>Laporan Penjualan</h2>");
        sb.append("<form method='get' action='/laporan' class='inline' style='margin-bottom:12px'>")
          .append("<input type='date' name='tanggal' value='").append(esc(rawDate)).append("'>")
          .append("<button type='submit'>Filter</button>")
          .append("<a href='/laporan' class='btn-link'>Reset</a>")
          .append("</form>");

        sb.append("<div class='stats'>")
          .append("<div class='stat'><span>Jumlah Transaksi</span><strong>").append(rekap.get("jumlah_transaksi")).append("</strong></div>")
          .append("<div class='stat'><span>Total Pendapatan</span><strong>").append(rupiah((Double) rekap.get("total_pendapatan"))).append("</strong></div>")
          .append("<div class='stat'><span>Rata-rata Transaksi</span><strong>").append(rupiah((Double) rekap.get("rata_rata_transaksi"))).append("</strong></div>")
          .append("</div>");

        @SuppressWarnings("unchecked")
        Map<String, Double> perMetode = (Map<String, Double>) rekap.get("per_metode");
        sb.append("<h3>Rekap per Metode</h3><ul>");
        for (Map.Entry<String, Double> entry : perMetode.entrySet()) {
            sb.append("<li>").append(esc(entry.getKey())).append(": <strong>")
              .append(rupiah(entry.getValue())).append("</strong></li>");
        }
        sb.append("</ul>");

        @SuppressWarnings("unchecked")
        List<Laporan.MenuTerlaris> terlaris = (List<Laporan.MenuTerlaris>) rekap.get("menu_terlaris");
        sb.append("<h3>Menu Terlaris</h3>");
        if (terlaris.isEmpty()) {
            sb.append("<p class='muted'>Belum ada data penjualan.</p>");
        } else {
            sb.append("<table><thead><tr><th>Menu</th><th>Terjual</th><th>Pendapatan</th></tr></thead><tbody>");
            for (Laporan.MenuTerlaris item : terlaris) {
                sb.append("<tr><td>").append(esc(item.namaMenu())).append("</td><td>")
                  .append(item.jumlahTerjual()).append("</td><td>")
                  .append(rupiah(item.pendapatan())).append("</td></tr>");
            }
            sb.append("</tbody></table>");
        }
        sb.append("</div>");

        sb.append("<div class='card'><h3>Riwayat Transaksi</h3>");
        if (transaksi.isEmpty()) {
            sb.append("<p class='muted'>Belum ada transaksi.</p>");
        } else {
            sb.append("<table><thead><tr><th>ID Bayar</th><th>Pesanan</th><th>Pelanggan</th><th>Metode</th><th>Total</th><th>Kembalian</th><th>Waktu</th></tr></thead><tbody>");
            for (Pembayaran p : transaksi) {
                sb.append("<tr>")
                  .append("<td><code>").append(esc(p.getIdPembayaran())).append("</code></td>")
                  .append("<td>").append(esc(p.getPesanan().getIdPesanan())).append("</td>")
                  .append("<td>").append(esc(p.getPesanan().getNamaPelanggan())).append("</td>")
                  .append("<td>").append(esc(p.getMetode().getValue())).append("</td>")
                  .append("<td>").append(rupiah(p.getTotalTagihan())).append("</td>")
                  .append("<td>").append(rupiah(p.getKembalian())).append("</td>")
                  .append("<td>").append(p.getWaktu() != null ? p.getWaktu().format(TIME_FMT) : "-").append("</td>")
                  .append("</tr>");
            }
            sb.append("</tbody></table>");
        }
        sb.append("</div>");

        sb.append(htmlFooter());
        sendHtml(ex, 200, sb.toString());
    }

    private static String renderNav(String active) {
        return "<header class='topbar'>"
            + "<div><strong>KasirKita</strong> <span class='muted'>(Java HttpServer)</span></div>"
            + "<nav>"
            + "<a href='/' class='" + ("/".equals(active) ? "active" : "") + "'>Kasir</a>"
            + "<a href='/laporan' class='" + ("/laporan".equals(active) ? "active" : "") + "'>Laporan</a>"
            + "</nav></header>";
    }

    private static String htmlHeader(String title) {
        return "<!DOCTYPE html><html lang='id'><head><meta charset='UTF-8'>"
            + "<meta name='viewport' content='width=device-width,initial-scale=1'>"
            + "<title>" + esc(title) + "</title>"
            + "<style>"
            + "body{font-family:system-ui,-apple-system,sans-serif;background:#f4f6f9;color:#1f2937;margin:0;padding:0}"
            + ".topbar{background:#111827;color:#fff;padding:12px 24px;display:flex;justify-content:space-between;align-items:center}"
            + ".topbar a{color:#d1d5db;text-decoration:none;margin-left:16px;font-weight:500}"
            + ".topbar a.active{color:#fff;text-decoration:underline}"
            + ".container{max-width:1150px;margin:20px auto;padding:0 16px}"
            + ".grid{display:grid;grid-template-columns:1.15fr 1fr;gap:16px}"
            + "@media(max-width:900px){.grid{grid-template-columns:1fr}}"
            + ".card{background:#fff;border-radius:10px;padding:18px;box-shadow:0 1px 4px rgba(0,0,0,.08)}"
            + "h2,h3{margin-top:0}"
            + "table{width:100%;border-collapse:collapse;font-size:14px}"
            + "th,td{padding:8px 6px;border-bottom:1px solid #e5e7eb;text-align:left}"
            + "input,select,button{padding:7px 10px;border:1px solid #d1d5db;border-radius:6px;font-size:14px}"
            + "button{background:#2563eb;color:#fff;border:none;cursor:pointer}"
            + "button:hover{background:#1d4ed8}"
            + "button.danger{background:#dc2626}"
            + "button.success{background:#059669}"
            + ".inline{display:flex;gap:6px;align-items:center;flex-wrap:wrap}"
            + ".stack{display:flex;flex-direction:column;gap:8px}"
            + ".row{display:flex;gap:8px;flex-wrap:wrap}"
            + ".total-box{margin:14px 0;padding:12px;background:#eff6ff;border-radius:8px;font-size:16px}"
            + ".alert{padding:10px 14px;border-radius:8px;margin-bottom:14px}"
            + ".alert.success{background:#d1fae5;color:#065f46}"
            + ".alert.danger{background:#fee2e2;color:#991b1b}"
            + ".alert.warning{background:#fef3c7;color:#92400e}"
            + ".muted{color:#6b7280;font-size:13px}"
            + ".stats{display:grid;grid-template-columns:repeat(3,1fr);gap:12px;margin-bottom:14px}"
            + ".stat{background:#f9fafb;border:1px solid #e5e7eb;border-radius:8px;padding:12px}"
            + ".stat span{display:block;font-size:12px;color:#6b7280}"
            + ".stat strong{font-size:18px}"
            + ".btn-link{padding:7px 10px;text-decoration:none;color:#374151;border:1px solid #d1d5db;border-radius:6px}"
            + "</style></head><body><div class='container'>";
    }

    private static String htmlFooter() {
        return "</div></body></html>";
    }

    private static String rupiah(double amount) {
        return String.format(Locale.US, "Rp%,.0f", amount);
    }

    private static String esc(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    private static Map<String, String> parseForm(HttpExchange ex) throws IOException {
        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        return parseQuery(body);
    }

    private static Map<String, String> parseQuery(String raw) {
        Map<String, String> map = new LinkedHashMap<>();
        if (raw == null || raw.isEmpty()) {
            return map;
        }
        for (String pair : raw.split("&")) {
            int idx = pair.indexOf('=');
            if (idx > 0) {
                String k = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8);
                String v = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8);
                map.put(k, v);
            }
        }
        return map;
    }

    private static void sendHtml(HttpExchange ex, int status, String html) throws IOException {
        byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void sendRedirect(HttpExchange ex, String location) throws IOException {
        ex.getResponseHeaders().set("Location", URLEncoder.encode(location, StandardCharsets.UTF_8)
            .replace("%2F", "/"));
        ex.sendResponseHeaders(302, -1);
        ex.close();
    }

    public static void main(String[] args) throws IOException {
        new WebServer().start();
    }
}
