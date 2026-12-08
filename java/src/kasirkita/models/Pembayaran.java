package kasirkita.models;

import java.time.LocalDateTime;
import kasirkita.interfaces.ProsesPembayaran;

/**
 * Proses pembayaran satu pesanan.
 * Cash: uang yang diterima harus >= total, kelebihannya jadi kembalian.
 * QRIS/Transfer: dianggap dibayar pas sesuai total tagihan.
 */
public class Pembayaran implements ProsesPembayaran {
    private final String idPembayaran;
    private final Pesanan pesanan;
    private final MetodePembayaran metode;
    private double jumlahBayar;
    private double kembalian;
    private double totalTagihan;
    private LocalDateTime waktu;
    private boolean berhasil;

    public Pembayaran(String idPembayaran, Pesanan pesanan, String metode, Double jumlahBayar) {
        this(idPembayaran, pesanan, MetodePembayaran.dariTeks(metode), jumlahBayar);
    }

    public Pembayaran(String idPembayaran, Pesanan pesanan, MetodePembayaran metode, Double jumlahBayar) {
        if (pesanan == null) {
            throw new IllegalArgumentException("Pesanan tidak boleh null.");
        }
        if (metode == null) {
            throw new IllegalArgumentException("Metode pembayaran tidak boleh null.");
        }
        this.idPembayaran = idPembayaran;
        this.pesanan = pesanan;
        this.metode = metode;
        this.jumlahBayar = (jumlahBayar != null) ? jumlahBayar : 0.0;
        this.kembalian = 0.0;
        this.totalTagihan = 0.0;
        this.waktu = null;
        this.berhasil = false;
    }

    public static Pembayaran pulihkan(
            String idPembayaran,
            Pesanan pesanan,
            MetodePembayaran metode,
            double jumlahBayar,
            double kembalian,
            double totalTagihan,
            LocalDateTime waktu,
            boolean berhasil) {
        Pembayaran p = new Pembayaran(idPembayaran, pesanan, metode, jumlahBayar);
        p.kembalian = kembalian;
        p.totalTagihan = totalTagihan;
        p.waktu = waktu;
        p.berhasil = berhasil;
        return p;
    }

    public String getIdPembayaran() {
        return idPembayaran;
    }

    public Pesanan getPesanan() {
        return pesanan;
    }

    public MetodePembayaran getMetode() {
        return metode;
    }

    public double getJumlahBayar() {
        return jumlahBayar;
    }

    public double getKembalian() {
        return kembalian;
    }

    public double getTotalTagihan() {
        return totalTagihan;
    }

    public LocalDateTime getWaktu() {
        return waktu;
    }

    @Override
    public boolean isBerhasil() {
        return berhasil;
    }

    /**
     * True jika lunas, False jika uang cash kurang.
     * Throw IllegalArgumentException jika pesanan kosong / sudah dibayar.
     */
    @Override
    public boolean prosesTransaksi() {
        if (berhasil || Pesanan.STATUS_LUNAS.equals(pesanan.getStatus())) {
            throw new IllegalArgumentException("Pesanan ini sudah dibayar.");
        }
        if (pesanan.isKosong()) {
            throw new IllegalArgumentException("Pesanan kosong tidak dapat dibayar.");
        }

        double total = pesanan.hitungTotal();
        if (metode != MetodePembayaran.CASH) {
            this.jumlahBayar = total;
        }
        if (this.jumlahBayar < total) {
            return false;
        }

        this.totalTagihan = total;
        this.kembalian = this.jumlahBayar - total;
        this.waktu = LocalDateTime.now();
        this.pesanan.tandaiLunas();
        this.berhasil = true;
        return true;
    }
}
