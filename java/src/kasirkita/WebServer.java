package kasirkita;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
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
 * sistem KasirKita di browser pada http://localhost:8080 dengan tampilan Bootstrap 5
 * dan dukungan gambar menu dari folder images/.
 */
public class WebServer {
    private static final int PORT = 8080;
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Path IMAGES_DIR = Path.of("images").toAbsolutePath().normalize();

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
        Files.createDirectories(IMAGES_DIR);
        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);
        server.createContext("/", this::handleIndex);
        server.createContext("/pesanan/pelanggan", this::handleUbahPelanggan);
        server.createContext("/tambah-item", this::handleTambahItem);
        server.createContext("/hapus-item", this::handleHapusItem);
        server.createContext("/menu/tambah", this::handleTambahMenu);
        server.createContext("/bayar", this::handleBayar);
        server.createContext("/laporan", this::handleLaporan);
        server.createContext("/images/", this::handleImages);
        server.setExecutor(null);
        server.start();
        System.out.println("Server KasirKita (Java) berjalan di http://localhost:" + PORT);
        System.out.println("Folder gambar lokal: " + IMAGES_DIR);
        System.out.println("Tekan Ctrl+C di terminal untuk menghentikan server.");
    }

    private void handleImages(HttpExchange ex) throws IOException {
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            ex.sendResponseHeaders(405, -1);
            ex.close();
            return;
        }
        String reqPath = ex.getRequestURI().getPath();
        String rel = reqPath.length() > "/images/".length() ? reqPath.substring("/images/".length()) : "";
        Path target = IMAGES_DIR.resolve(rel).normalize();

        if (rel.isEmpty() || !target.startsWith(IMAGES_DIR) || !Files.isRegularFile(target)) {
            ex.sendResponseHeaders(404, -1);
            ex.close();
            return;
        }

        byte[] data = Files.readAllBytes(target);
        ex.getResponseHeaders().set("Content-Type", detectContentType(target.getFileName().toString()));
        ex.sendResponseHeaders(200, data.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(data);
        }
    }

    private static String detectContentType(String filename) {
        String lower = filename.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
        if (lower.endsWith(".webp")) return "image/webp";
        if (lower.endsWith(".gif")) return "image/gif";
        if (lower.endsWith(".svg")) return "image/svg+xml";
        return "application/octet-stream";
    }

    private void handleIndex(HttpExchange ex) throws IOException {
        if (!"/".equals(ex.getRequestURI().getPath())) {
            ex.sendResponseHeaders(404, -1);
            ex.close();
            return;
        }
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendRedirect(ex, "/");
            return;
        }

        Pesanan pesanan = pastikanPesanan();
        List<Menu> menuList = db.daftarMenu();
        List<DetailPesanan> items = pesanan.getItems();
        String[] flash = consumeFlash();

        StringBuilder sb = new StringBuilder();
        sb.append("<!doctype html><html lang='id'><head><meta charset='utf-8'>")
          .append("<meta name='viewport' content='width=device-width,initial-scale=1'>")
          .append("<title>Kasir Kita — Warung yang lebih rapi</title>")
          .append("<link href='https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css' rel='stylesheet'>")
          .append("<link rel='preconnect' href='https://fonts.googleapis.com'>")
          .append("<link rel='preconnect' href='https://fonts.gstatic.com' crossorigin>")
          .append("<link href='https://fonts.googleapis.com/css2?family=DM+Sans:wght@400;500;600;700;800&family=Plus+Jakarta+Sans:wght@500;600;700;800&display=swap' rel='stylesheet'>")
          .append("<style>")
          .append(":root{--ink:#17352d;--green:#18845b;--lime:#d7f36a;--muted:#71837c;--line:#e8eee9}")
          .append("*{box-sizing:border-box}body{margin:0;background:#f5f8f5;color:var(--ink);font-family:'DM Sans',sans-serif}")
          .append(".navbar{background:#133d32}.brand-mark{width:38px;height:38px;display:grid;place-items:center;border-radius:13px;background:var(--lime);color:#17352d;font-weight:800}")
          .append(".navbar-brand{font-family:'Plus Jakarta Sans',sans-serif}.nav-link-soft{color:#e0ede7;text-decoration:none}.nav-link-soft:hover{color:#fff}")
          .append(".hero{position:relative;overflow:hidden;border-radius:25px;padding:30px 34px;background:linear-gradient(115deg,#174f3d 0%,#217958 62%,#64a45d 100%);color:white;box-shadow:0 18px 38px #17352d1c}")
          .append(".hero:after{content:'🍃';position:absolute;right:8%;top:-36px;font-size:160px;opacity:.12;transform:rotate(-20deg)}.hero>*{position:relative;z-index:1}")
          .append(".hero h1{font:800 clamp(1.7rem,3vw,2.45rem)/1.15 'Plus Jakarta Sans',sans-serif;max-width:560px;letter-spacing:-.04em}.hero p{max-width:500px;color:#d8eee2}")
          .append(".hero-pill{display:inline-flex;align-items:center;gap:7px;border:1px solid #ffffff42;border-radius:99px;padding:6px 11px;background:#ffffff12;font-size:.78rem}")
          .append(".hero-stat{border-left:1px solid #ffffff42;padding-left:18px}.hero-stat strong{display:block;font:800 1.35rem 'Plus Jakarta Sans',sans-serif}")
          .append(".section-title{font:700 1.08rem 'Plus Jakarta Sans',sans-serif}.subtle{color:var(--muted)}")
          .append(".surface{background:white;border:1px solid var(--line);border-radius:20px;box-shadow:0 8px 24px #1d3b2b08}")
          .append(".menu-card{height:100%;background:#fff;border:1px solid var(--line);border-radius:17px;padding:15px;transition:.18s ease}")
          .append(".menu-card:hover{transform:translateY(-3px);border-color:#b9d8c5;box-shadow:0 12px 26px #17352d12}")
          .append(".food-icon{width:48px;height:48px;display:grid;place-items:center;border-radius:15px;background:#eff8ec;font-size:1.5rem}")
          .append(".menu-img{width:100%;height:140px;object-fit:cover;border-radius:12px;margin-bottom:12px;border:1px solid var(--line)}")
          .append(".menu-name{font:700 .98rem 'Plus Jakarta Sans',sans-serif}.price{color:var(--green);font-weight:800}")
          .append(".category-chip{display:inline-block;border-radius:99px;padding:4px 9px;background:#eef6ef;color:#4e7161;font-size:.72rem}")
          .append(".btn-success{background:var(--green);border-color:var(--green)}.btn-success:hover{background:#126b49;border-color:#126b49}")
          .append(".form-control,.form-select{min-height:43px;border-color:#dae4de;border-radius:11px}")
          .append(".form-control:focus,.form-select:focus{border-color:#7dc49d;box-shadow:0 0 0 .2rem #18845b20}")
          .append(".order-card{position:sticky;top:18px}.order-head{background:#f1f8ee;border-radius:14px;padding:13px}")
          .append(".table>:not(caption)>*>*{padding:.75rem .4rem;border-color:#eff2ef}.total-box{background:#f4f8f3;border-radius:14px;padding:14px}")
          .append(".empty-state{border:1px dashed #d7e3da;border-radius:14px;background:#fafcf9}.search-wrap{max-width:275px}")
          .append(".accordion-button:not(.collapsed){background:#eff8ee;color:var(--ink);box-shadow:none}.accordion-button:focus{box-shadow:none}")
          .append("@media(max-width:991px){.order-card{position:static}.hero-stat{border:0;padding:0}.hero:after{right:-15px;top:auto;bottom:-45px;font-size:120px}}")
          .append("</style></head><body>");

        // Navbar
        sb.append("<nav class='navbar navbar-dark'><div class='container py-2'>")
          .append("<a class='navbar-brand d-flex align-items-center gap-2' href='/'><span class='brand-mark'>KK</span><span class='fw-bold'>Kasir Kita</span></a>")
          .append("<div class='d-flex align-items-center gap-3'>")
          .append("<span class='small text-white-50 d-none d-sm-inline'>Halo, <strong class='text-white'>").append(esc(kasir.getNama())).append("</strong></span>")
          .append("<a class='nav-link-soft small' href='/laporan'>📈 Laporan</a>")
          .append("<span class='badge rounded-pill text-bg-light'>Java OOP</span>")
          .append("</div></div></nav>");

        sb.append("<main class='container py-4 py-lg-5'>");

        // Hero
        sb.append("<section class='hero mb-4 mb-lg-5'><div class='row align-items-center g-4'>")
          .append("<div class='col-lg-8'><span class='hero-pill mb-3'>✦ SISTEM KASIR WARUNG</span>")
          .append("<h1>Pesanan rapi,<br>pelanggan happy.</h1>")
          .append("<p class='mb-3'>Pilih menu favorit, hitung otomatis, dan selesaikan transaksi dalam beberapa klik.</p>")
          .append("<div class='small text-white-50'>ID pesanan aktif <strong class='text-white'>").append(esc(pesanan.getIdPesanan())).append("</strong></div></div>")
          .append("<div class='col-lg-4'><div class='d-flex justify-content-lg-end gap-4'>")
          .append("<div class='hero-stat'><strong>").append(menuList.size()).append("</strong><span class='small text-white-50'>pilihan menu</span></div>")
          .append("<div class='hero-stat'><strong>3</strong><span class='small text-white-50'>cara bayar</span></div>")
          .append("</div></div></div></section>");

        if (!flash[0].isEmpty()) {
            sb.append("<div class='alert alert-").append(esc(flash[1])).append(" alert-dismissible fade show rounded-4' role='alert'>")
              .append(esc(flash[0]))
              .append("<button class='btn-close' data-bs-dismiss='alert' aria-label='Tutup'></button></div>");
        }

        sb.append("<div class='row g-4 align-items-start'>");

        // Kolom Kiri: Menu
        sb.append("<section class='col-lg-7'>")
          .append("<div class='d-flex flex-wrap align-items-end justify-content-between gap-3 mb-3'>")
          .append("<div><div class='small text-success fw-bold text-uppercase'>Dibuat dengan bahan pilihan</div>")
          .append("<h2 class='section-title mb-1'>Jelajahi menu</h2>")
          .append("<div class='small subtle'>Pilih yang bikin selera, sisanya biar kami hitung.</div></div>")
          .append("<div class='search-wrap input-group'><span class='input-group-text bg-white border-end-0 rounded-start-3'>⌕</span>")
          .append("<input id='searchMenu' class='form-control border-start-0' placeholder='Cari menu...' aria-label='Cari menu'></div></div>");

        sb.append("<div class='d-flex gap-2 flex-wrap mb-3'>")
          .append("<button class='btn btn-sm btn-success rounded-pill px-3 filter-btn' data-filter='Semua'>Semua</button>")
          .append("<button class='btn btn-sm btn-outline-success rounded-pill px-3 filter-btn' data-filter='Makanan'>🍛 Makanan</button>")
          .append("<button class='btn btn-sm btn-outline-success rounded-pill px-3 filter-btn' data-filter='Minuman'>🥤 Minuman</button></div>");

        sb.append("<div class='row g-3' id='menuGrid'>");
        for (Menu m : menuList) {
            boolean isMakanan = "Makanan".equals(m.getKategori());
            String badgeDetail = isMakanan
                ? "🌶️ " + ((Makanan) m).getTingkatPedas()
                : "❄️ " + ((Minuman) m).getSuhu();
            String icon = isMakanan ? "🍛" : "🥤";

            sb.append("<div class='col-sm-6 menu-entry' data-name='").append(esc(m.getNama().toLowerCase(Locale.ROOT)))
              .append("' data-category='").append(esc(m.getKategori())).append("'>")
              .append("<article class='menu-card'>");

            if (!m.getGambar().isEmpty()) {
                sb.append("<img src='").append(esc(m.getGambar())).append("' class='menu-img' alt='").append(esc(m.getNama())).append("'>");
                sb.append("<div class='d-flex justify-content-end mb-2'><span class='category-chip'>").append(esc(m.getKategori())).append("</span></div>");
            } else {
                sb.append("<div class='d-flex justify-content-between align-items-start mb-3'>")
                  .append("<div class='food-icon'>").append(icon).append("</div>")
                  .append("<span class='category-chip'>").append(esc(m.getKategori())).append("</span></div>");
            }

            sb.append("<div class='d-flex justify-content-between align-items-start gap-2'>")
              .append("<div><div class='menu-name'>").append(esc(m.getNama())).append("</div>")
              .append("<div class='small subtle mt-1'>").append(esc(badgeDetail)).append("</div></div>")
              .append("<div class='price text-nowrap'>").append(rupiah(m.getHarga())).append("</div></div>")
              .append("<form class='d-flex gap-2 mt-3' action='/tambah-item' method='post'>")
              .append("<input type='hidden' name='id_menu' value='").append(esc(m.getIdMenu())).append("'>")
              .append("<input class='form-control' type='number' name='jumlah' min='1' value='1' aria-label='Jumlah ").append(esc(m.getNama())).append("' required>")
              .append("<button class='btn btn-success rounded-3 px-3' type='submit'>＋ Tambah</button></form>")
              .append("</article></div>");
        }
        sb.append("<div id='noMenu' class='col-12 d-none'><div class='empty-state p-4 text-center subtle'>Menu yang dicari belum ada. Coba kata kunci lain.</div></div></div>");

        // Accordion tambah menu baru (dengan field gambar opsional)
        sb.append("<div class='accordion surface mt-4' id='menuAdmin'><div class='accordion-item border-0 rounded-4'>")
          .append("<h3 class='accordion-header'><button class='accordion-button collapsed rounded-4 fw-semibold' type='button' data-bs-toggle='collapse' data-bs-target='#formMenu' aria-expanded='false'>")
          .append("＋ Tambahkan menu baru <span class='small subtle ms-2 fw-normal'>— atur katalog warung</span></button></h3>")
          .append("<div id='formMenu' class='accordion-collapse collapse' data-bs-parent='#menuAdmin'><div class='accordion-body pt-1'>")
          .append("<form action='/menu/tambah' method='post' class='row g-3'>")
          .append("<div class='col-sm-4'><label class='form-label small fw-semibold'>ID menu</label><input class='form-control' name='id_menu' placeholder='M04 / D04' required></div>")
          .append("<div class='col-sm-8'><label class='form-label small fw-semibold'>Nama menu</label><input class='form-control' name='nama' placeholder='Contoh: Bakso Kuah' required></div>")
          .append("<div class='col-sm-6'><label class='form-label small fw-semibold'>Kategori</label><select class='form-select' id='kategoriMenu' name='kategori' required><option value='Makanan'>Makanan</option><option value='Minuman'>Minuman</option></select></div>")
          .append("<div class='col-sm-6'><label class='form-label small fw-semibold'>Harga (Rp)</label><input class='form-control' type='number' name='harga' min='1' step='500' placeholder='12000' required></div>")
          .append("<div class='col-12' id='pedasField'><label class='form-label small fw-semibold'>Tingkat pedas</label><select class='form-select' name='tingkat_pedas'><option>Tidak Pedas</option><option selected>Sedang</option><option>Pedas</option></select></div>")
          .append("<div class='col-12 d-none' id='suhuField'><label class='form-label small fw-semibold'>Suhu minuman</label><select class='form-select' name='suhu'><option selected>Dingin</option><option>Hangat</option><option>Panas</option></select></div>")
          .append("<div class='col-12'><label class='form-label small fw-semibold'>Gambar menu <span class='fw-normal subtle'>(opsional: /images/nama.jpg atau URL)</span></label><input class='form-control' name='gambar' placeholder='/images/bakso.jpg atau https://...'></div>")
          .append("<div class='col-12 d-flex justify-content-end'><button class='btn btn-success rounded-3 px-4' type='submit'>Simpan menu</button></div>")
          .append("</form></div></div></div></div>");

        sb.append("</section>");

        // Kolom Kanan: Pesanan
        sb.append("<aside class='col-lg-5'><div class='surface order-card p-3 p-md-4'>")
          .append("<div class='d-flex justify-content-between align-items-center mb-3'>")
          .append("<div><div class='small text-success fw-bold text-uppercase'>Ringkasan</div><h2 class='section-title mb-0'>Pesananmu</h2></div>")
          .append("<span class='badge rounded-pill text-bg-success'>").append(items.size()).append(" item</span></div>");

        sb.append("<form class='order-head mb-3' action='/pesanan/pelanggan' method='post'>")
          .append("<label class='form-label small fw-semibold mb-1' for='nama'>Untuk siapa pesanan ini?</label>")
          .append("<div class='input-group'><input id='nama' class='form-control bg-white' name='nama_pelanggan' value='").append(esc(pesanan.getNamaPelanggan())).append("' required>")
          .append("<button class='btn btn-outline-success bg-white' type='submit'>Simpan</button></div></form>");

        if (!items.isEmpty()) {
            sb.append("<div class='table-responsive'><table class='table align-middle mb-2'><thead><tr class='small subtle'><th>MENU</th><th class='text-center'>QTY</th><th class='text-end'>TOTAL</th><th></th></tr></thead><tbody>");
            for (DetailPesanan item : items) {
                sb.append("<tr>")
                  .append("<td><div class='fw-semibold small'>").append(esc(item.getMenu().getNama())).append("</div>")
                  .append("<small class='subtle'>").append(rupiah(item.getHargaSatuan())).append("</small></td>")
                  .append("<td class='text-center'>").append(item.getJumlah()).append("</td>")
                  .append("<td class='text-end text-nowrap fw-semibold'>").append(rupiah(item.hitungSubtotal())).append("</td>")
                  .append("<td><form action='/hapus-item' method='post'><input type='hidden' name='id_menu' value='").append(esc(item.getMenu().getIdMenu())).append("'>")
                  .append("<button class='btn btn-sm btn-light text-danger rounded-circle' aria-label='Hapus ").append(esc(item.getMenu().getNama())).append("'>×</button></form></td>")
                  .append("</tr>");
            }
            sb.append("</tbody></table></div>");
        } else {
            sb.append("<div class='empty-state text-center p-4 mb-3'><div class='fs-2 mb-2'>🧺</div><div class='fw-semibold'>Keranjang masih kosong</div><div class='small subtle'>Yuk pilih menu favoritmu di sebelah.</div></div>");
        }

        sb.append("<div class='total-box d-flex justify-content-between align-items-center'>")
          .append("<div><div class='small subtle'>Total pembayaran</div><div class='small subtle'>Sudah termasuk semua item</div></div>")
          .append("<strong class='h4 mb-0 price'>").append(rupiah(pesanan.hitungTotal())).append("</strong></div>");

        sb.append("<form action='/bayar' method='post' class='mt-3'>")
          .append("<label class='form-label small fw-semibold' for='metode'>Pilih metode pembayaran</label>")
          .append("<select id='metode' class='form-select mb-3' name='metode' required>")
          .append("<option value='Cash'>💵 Tunai</option><option value='QRIS'>📱 QRIS</option><option value='Transfer'>🏦 Transfer</option></select>")
          .append("<div id='cashField'><label class='form-label small fw-semibold' for='bayar'>Uang diterima <span class='fw-normal subtle'>(khusus tunai)</span></label>")
          .append("<input id='bayar' class='form-control mb-3' type='number' name='jumlah_bayar' min='0' placeholder='Contoh: 50000'></div>")
          .append("<button class='btn btn-success w-100 rounded-3 py-2 fw-semibold' type='submit'").append(items.isEmpty() ? " disabled" : "").append(">Proses pembayaran <span class='ms-1'>→</span></button>")
          .append("<div class='text-center small subtle mt-2'>Pembayaran aman diproses oleh kasir</div></form>");

        sb.append("</div><div class='text-center small subtle mt-3'>✨ Terima kasih sudah belanja di warung kami</div></aside>");
        sb.append("</div><p class='text-center small subtle mt-5 mb-0'>Kasir Kita · Demo proyek Pemrograman Berorientasi Objek (Java)</p></main>");

        sb.append("<script src='https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js'></script>");
        sb.append("<script>")
          .append("const search=document.getElementById('searchMenu'),entries=[...document.querySelectorAll('.menu-entry')],noMenu=document.getElementById('noMenu');")
          .append("let activeFilter='Semua';function filterMenus(){let shown=0;entries.forEach(el=>{const ok=el.dataset.name.includes(search.value.toLowerCase())&&(activeFilter==='Semua'||el.dataset.category===activeFilter);el.classList.toggle('d-none',!ok);if(ok)shown++});noMenu.classList.toggle('d-none',shown!==0)}")
          .append("search.addEventListener('input',filterMenus);")
          .append("document.querySelectorAll('.filter-btn').forEach(btn=>btn.addEventListener('click',()=>{activeFilter=btn.dataset.filter;document.querySelectorAll('.filter-btn').forEach(b=>{b.classList.toggle('btn-success',b===btn);b.classList.toggle('btn-outline-success',b!==btn)});filterMenus()}));")
          .append("const category=document.getElementById('kategoriMenu');category.addEventListener('change',()=>{const food=category.value==='Makanan';document.getElementById('pedasField').classList.toggle('d-none',!food);document.getElementById('suhuField').classList.toggle('d-none',food)});")
          .append("const metode=document.getElementById('metode');metode.addEventListener('change',()=>{document.getElementById('cashField').classList.toggle('d-none',metode.value!=='Cash')});")
          .append("</script></body></html>");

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
                String gambar = form.getOrDefault("gambar", "");

                Menu data;
                if ("Makanan".equals(kategori)) {
                    data = new Makanan(idMenu, nama, harga, form.getOrDefault("tingkat_pedas", "Sedang"), gambar);
                } else if ("Minuman".equals(kategori)) {
                    data = new Minuman(idMenu, nama, harga, form.getOrDefault("suhu", "Dingin"), gambar);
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
        List<Pembayaran> transaksi = new ArrayList<>(db.getLaporan().getSemuaTransaksi());
        if (tanggal != null) {
            LocalDate filterDate = tanggal;
            transaksi = new ArrayList<>(
                transaksi.stream()
                    .filter(p -> p.getWaktu() != null && p.getWaktu().toLocalDate().equals(filterDate))
                    .toList()
            );
        }
        Collections.reverse(transaksi);

        StringBuilder sb = new StringBuilder();
        sb.append("<!doctype html><html lang='id'><head><meta charset='utf-8'>")
          .append("<meta name='viewport' content='width=device-width,initial-scale=1'>")
          .append("<title>Laporan · Kasir Kita</title>")
          .append("<link href='https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css' rel='stylesheet'>")
          .append("<style>body{background:#f4f6f8;color:#182230}.navbar{background:#173f35}.card{border:0;box-shadow:0 8px 26px #10251d0c;border-radius:16px}.metric{color:#16704c}</style></head><body>");

        sb.append("<nav class='navbar navbar-dark'><div class='container py-2'>")
          .append("<a class='navbar-brand fw-bold' href='/'>← Kasir Kita</a>")
          .append("<span class='text-white'>Laporan penjualan</span></div></nav>");

        sb.append("<main class='container py-4 py-lg-5'>")
          .append("<div class='d-flex flex-wrap justify-content-between align-items-end gap-3 mb-4'>")
          .append("<div><div class='text-success fw-semibold small text-uppercase'>Ringkasan</div>")
          .append("<h1 class='h3 mb-1'>Laporan penjualan</h1>")
          .append("<div class='text-secondary'>Rekap dari transaksi yang berhasil dibayar.</div></div>")
          .append("<form class='d-flex gap-2' method='get' action='/laporan'>")
          .append("<input class='form-control' type='date' name='tanggal' value='").append(esc(rawDate)).append("' aria-label='Filter tanggal'>")
          .append("<button class='btn btn-success'>Tampilkan</button>")
          .append("<a class='btn btn-outline-secondary' href='/laporan'>Semua</a></form></div>");

        if (!flash[0].isEmpty()) {
            sb.append("<div class='alert alert-").append(esc(flash[1])).append("'>")
              .append(esc(flash[0])).append("</div>");
        }

        sb.append("<div class='row g-3 mb-4'>")
          .append("<div class='col-md-4'><div class='card p-4 h-100'><div class='small text-secondary'>Jumlah transaksi</div><div class='display-6 fw-bold metric'>").append(rekap.get("jumlah_transaksi")).append("</div></div></div>")
          .append("<div class='col-md-4'><div class='card p-4 h-100'><div class='small text-secondary'>Total pendapatan</div><div class='h3 fw-bold metric mt-2'>").append(rupiah((Double) rekap.get("total_pendapatan"))).append("</div></div></div>")
          .append("<div class='col-md-4'><div class='card p-4 h-100'><div class='small text-secondary'>Rata-rata transaksi</div><div class='h3 fw-bold metric mt-2'>").append(rupiah((Double) rekap.get("rata_rata_transaksi"))).append("</div></div></div>")
          .append("</div>");

        sb.append("<div class='row g-3'><div class='col-lg-7'><div class='card p-4'><h2 class='h5'>Riwayat transaksi</h2>");
        if (!transaksi.isEmpty()) {
            sb.append("<div class='table-responsive'><table class='table align-middle'><thead><tr><th>ID</th><th>Waktu</th><th>Metode</th><th class='text-end'>Total</th></tr></thead><tbody>");
            for (Pembayaran p : transaksi) {
                sb.append("<tr><td>").append(esc(p.getIdPembayaran())).append("</td><td>")
                  .append(p.getWaktu() != null ? p.getWaktu().format(TIME_FMT) : "-").append("</td><td>")
                  .append(esc(p.getMetode().getValue())).append("</td><td class='text-end'>")
                  .append(rupiah(p.getTotalTagihan())).append("</td></tr>");
            }
            sb.append("</tbody></table></div>");
        } else {
            sb.append("<p class='text-secondary mb-0'>Belum ada transaksi pada periode ini.</p>");
        }
        sb.append("</div></div>");

        sb.append("<div class='col-lg-5'><div class='card p-4 mb-3'><h2 class='h5'>Pendapatan per metode</h2>");
        @SuppressWarnings("unchecked")
        Map<String, Double> perMetode = (Map<String, Double>) rekap.get("per_metode");
        for (Map.Entry<String, Double> entry : perMetode.entrySet()) {
            sb.append("<div class='d-flex justify-content-between border-bottom py-2'><span>")
              .append(esc(entry.getKey())).append("</span><strong>")
              .append(rupiah(entry.getValue())).append("</strong></div>");
        }
        sb.append("</div>");

        sb.append("<div class='card p-4'><h2 class='h5'>Menu terlaris</h2>");
        @SuppressWarnings("unchecked")
        List<Laporan.MenuTerlaris> terlaris = (List<Laporan.MenuTerlaris>) rekap.get("menu_terlaris");
        if (!terlaris.isEmpty()) {
            for (Laporan.MenuTerlaris item : terlaris) {
                sb.append("<div class='d-flex justify-content-between border-bottom py-2 gap-3'><span>")
                  .append(esc(item.namaMenu())).append(" <small class='text-secondary'>× ")
                  .append(item.jumlahTerjual()).append("</small></span><strong class='text-nowrap'>")
                  .append(rupiah(item.pendapatan())).append("</strong></div>");
            }
        } else {
            sb.append("<p class='text-secondary mb-0'>Belum ada data penjualan.</p>");
        }
        sb.append("</div></div></div></main></body></html>");

        sendHtml(ex, 200, sb.toString());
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
