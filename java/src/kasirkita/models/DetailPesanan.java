package kasirkita.models;

/**
 * Satu baris item dalam pesanan. Relasi Agregasi ke Menu.
 * Harga satuan disalin (snapshot) saat item dibuat, supaya perubahan harga
 * menu di kemudian hari tidak mengubah total pesanan yang sudah ada.
 */
public class DetailPesanan {
    private final Menu menu;
    private int jumlah;
    private final double hargaSatuan;

    public DetailPesanan(Menu menu, int jumlah) {
        if (menu == null) {
            throw new IllegalArgumentException("Menu tidak boleh null.");
        }
        if (jumlah <= 0) {
            throw new IllegalArgumentException("Jumlah item harus lebih dari 0.");
        }
        this.menu = menu;
        this.jumlah = jumlah;
        this.hargaSatuan = menu.getHarga();
    }

    public static DetailPesanan pulihkan(Menu menu, int jumlah, double hargaSatuan) {
        return new DetailPesanan(menu, jumlah, hargaSatuan);
    }

    private DetailPesanan(Menu menu, int jumlah, double hargaSatuan) {
        this.menu = menu;
        this.jumlah = jumlah;
        this.hargaSatuan = hargaSatuan;
    }

    public Menu getMenu() {
        return menu;
    }

    public int getJumlah() {
        return jumlah;
    }

    public double getHargaSatuan() {
        return hargaSatuan;
    }

    public void tambahJumlah(int tambahan) {
        if (tambahan <= 0) {
            throw new IllegalArgumentException("Jumlah tambahan harus lebih dari 0.");
        }
        this.jumlah += tambahan;
    }

    public double hitungSubtotal() {
        return hargaSatuan * jumlah;
    }
}
