package kasirkita.models;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Pesanan pelanggan. Relasi Komposisi ke DetailPesanan:
 * DetailPesanan dibuat dan dimiliki oleh Pesanan, tidak berdiri sendiri.
 */
public class Pesanan {
    public static final String STATUS_BELUM_BAYAR = "Belum Bayar";
    public static final String STATUS_LUNAS = "Lunas";

    private final String idPesanan;
    private String namaPelanggan;
    private final LocalDateTime waktu;
    private final List<DetailPesanan> items;
    private String status;

    public Pesanan(String idPesanan, String namaPelanggan) {
        if (namaPelanggan == null || namaPelanggan.trim().isEmpty()) {
            throw new IllegalArgumentException("Nama pelanggan tidak boleh kosong.");
        }
        this.idPesanan = idPesanan;
        this.namaPelanggan = namaPelanggan.trim();
        this.waktu = LocalDateTime.now();
        this.items = new ArrayList<>();
        this.status = STATUS_BELUM_BAYAR;
    }

    public static Pesanan pulihkan(
            String idPesanan,
            String namaPelanggan,
            LocalDateTime waktu,
            String status,
            List<DetailPesanan> items) {
        Pesanan p = new Pesanan(idPesanan, namaPelanggan, waktu, status);
        p.items.addAll(items);
        return p;
    }

    private Pesanan(String idPesanan, String namaPelanggan, LocalDateTime waktu, String status) {
        this.idPesanan = idPesanan;
        this.namaPelanggan = namaPelanggan;
        this.waktu = waktu;
        this.items = new ArrayList<>();
        this.status = status;
    }

    public String getIdPesanan() {
        return idPesanan;
    }

    public String getNamaPelanggan() {
        return namaPelanggan;
    }

    public void setNamaPelanggan(String namaPelanggan) {
        if (namaPelanggan == null || namaPelanggan.trim().isEmpty()) {
            throw new IllegalArgumentException("Nama pelanggan tidak boleh kosong.");
        }
        this.namaPelanggan = namaPelanggan.trim();
    }

    public LocalDateTime getWaktu() {
        return waktu;
    }

    public String getStatus() {
        return status;
    }

    public boolean isKosong() {
        return items.isEmpty();
    }

    private void pastikanBelumLunas() {
        if (STATUS_LUNAS.equals(status)) {
            throw new IllegalArgumentException("Pesanan sudah lunas dan tidak dapat diubah.");
        }
    }

    public void tambahItem(Menu menu, int jumlah) {
        pastikanBelumLunas();
        if (menu == null) {
            throw new IllegalArgumentException("Menu tidak boleh null.");
        }
        for (DetailPesanan item : items) {
            if (item.getMenu().getIdMenu().equals(menu.getIdMenu())) {
                item.tambahJumlah(jumlah);
                return;
            }
        }
        items.add(new DetailPesanan(menu, jumlah));
    }

    public void hapusItem(String idMenu) {
        pastikanBelumLunas();
        Iterator<DetailPesanan> iterator = items.iterator();
        while (iterator.hasNext()) {
            DetailPesanan item = iterator.next();
            if (item.getMenu().getIdMenu().equals(idMenu)) {
                iterator.remove();
                return;
            }
        }
        throw new IllegalArgumentException("Menu '" + idMenu + "' tidak ada di pesanan ini.");
    }

    public double hitungTotal() {
        double total = 0.0;
        for (DetailPesanan item : items) {
            total += item.hitungSubtotal();
        }
        return total;
    }

    public List<DetailPesanan> getItems() {
        return new ArrayList<>(items); // salinan, supaya list asli tetap terlindungi
    }

    /**
     * Dipanggil oleh Pembayaran setelah pembayaran berhasil.
     */
    public void tandaiLunas() {
        this.status = STATUS_LUNAS;
    }
}
