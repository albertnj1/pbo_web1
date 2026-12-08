package kasirkita.models;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Rekap penjualan dari pembayaran yang berhasil.
 */
public class Laporan {
    public record MenuTerlaris(String namaMenu, int jumlahTerjual, double pendapatan) {}

    private final List<Pembayaran> riwayatTransaksi = new ArrayList<>();

    public void catatTransaksi(Pembayaran pembayaran) {
        if (pembayaran == null || !pembayaran.isBerhasil()) {
            throw new IllegalArgumentException("Hanya pembayaran yang berhasil yang bisa dicatat.");
        }
        if (riwayatTransaksi.contains(pembayaran)) {
            throw new IllegalArgumentException("Transaksi ini sudah tercatat.");
        }
        riwayatTransaksi.add(pembayaran);
    }

    public List<Pembayaran> getSemuaTransaksi() {
        return new ArrayList<>(riwayatTransaksi);
    }

    private List<Pembayaran> filter(LocalDate tanggal) {
        if (tanggal == null) {
            return riwayatTransaksi;
        }
        List<Pembayaran> hasil = new ArrayList<>();
        for (Pembayaran p : riwayatTransaksi) {
            if (p.getWaktu() != null && p.getWaktu().toLocalDate().equals(tanggal)) {
                hasil.add(p);
            }
        }
        return hasil;
    }

    public int jumlahTransaksi() {
        return jumlahTransaksi(null);
    }

    public int jumlahTransaksi(LocalDate tanggal) {
        return filter(tanggal).size();
    }

    public double hitungTotalPendapatan() {
        return hitungTotalPendapatan(null);
    }

    public double hitungTotalPendapatan(LocalDate tanggal) {
        double total = 0.0;
        for (Pembayaran p : filter(tanggal)) {
            total += p.getTotalTagihan();
        }
        return total;
    }

    public Map<String, Double> rekapPerMetode() {
        return rekapPerMetode(null);
    }

    public Map<String, Double> rekapPerMetode(LocalDate tanggal) {
        Map<String, Double> hasil = new LinkedHashMap<>();
        for (MetodePembayaran m : MetodePembayaran.values()) {
            hasil.put(m.getValue(), 0.0);
        }
        for (Pembayaran p : filter(tanggal)) {
            String key = p.getMetode().getValue();
            hasil.put(key, hasil.get(key) + p.getTotalTagihan());
        }
        return hasil;
    }

    public List<MenuTerlaris> menuTerlaris() {
        return menuTerlaris(5, null);
    }

    public List<MenuTerlaris> menuTerlaris(int n, LocalDate tanggal) {
        Map<String, int[]> jumlahMap = new LinkedHashMap<>();
        Map<String, Double> pendapatanMap = new LinkedHashMap<>();

        for (Pembayaran p : filter(tanggal)) {
            for (DetailPesanan item : p.getPesanan().getItems()) {
                String nama = item.getMenu().getNama();
                jumlahMap.computeIfAbsent(nama, k -> new int[1])[0] += item.getJumlah();
                pendapatanMap.put(
                    nama,
                    pendapatanMap.getOrDefault(nama, 0.0) + item.hitungSubtotal()
                );
            }
        }

        List<MenuTerlaris> urut = new ArrayList<>();
        for (String nama : jumlahMap.keySet()) {
            urut.add(new MenuTerlaris(nama, jumlahMap.get(nama)[0], pendapatanMap.get(nama)));
        }
        urut.sort((a, b) -> Integer.compare(b.jumlahTerjual(), a.jumlahTerjual()));
        return urut.subList(0, Math.min(n, urut.size()));
    }

    public Map<String, Object> rekapPenjualan() {
        return rekapPenjualan(null);
    }

    public Map<String, Object> rekapPenjualan(LocalDate tanggal) {
        int jumlah = jumlahTransaksi(tanggal);
        double total = hitungTotalPendapatan(tanggal);
        Map<String, Object> rekap = new LinkedHashMap<>();
        rekap.put("tanggal", tanggal);
        rekap.put("jumlah_transaksi", jumlah);
        rekap.put("total_pendapatan", total);
        rekap.put("rata_rata_transaksi", jumlah > 0 ? total / jumlah : 0.0);
        rekap.put("per_metode", rekapPerMetode(tanggal));
        rekap.put("menu_terlaris", menuTerlaris(5, tanggal));
        return rekap;
    }
}
