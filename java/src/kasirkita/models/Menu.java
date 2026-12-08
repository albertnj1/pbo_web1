package kasirkita.models;

import kasirkita.interfaces.MenuInfo;

/**
 * Kelas abstrak untuk semua item menu (Abstraksi).
 * Tidak bisa dibuat objeknya langsung; harus lewat Makanan atau Minuman.
 */
public abstract class Menu implements MenuInfo {
    protected final String idMenu;
    protected final String nama;
    private double harga; // Private (Enkapsulasi)

    public Menu(String idMenu, String nama, double harga) {
        if (idMenu == null || idMenu.trim().isEmpty()) {
            throw new IllegalArgumentException("ID menu tidak boleh kosong.");
        }
        if (nama == null || nama.trim().isEmpty()) {
            throw new IllegalArgumentException("Nama menu tidak boleh kosong.");
        }
        this.idMenu = idMenu.trim();
        this.nama = nama.trim();
        this.harga = validasiHarga(harga);
    }

    protected static double validasiHarga(double harga) {
        if (harga <= 0) {
            throw new IllegalArgumentException("Harga harus lebih dari 0.");
        }
        return harga;
    }

    @Override
    public String getIdMenu() {
        return idMenu;
    }

    @Override
    public String getNama() {
        return nama;
    }

    @Override
    public double getHarga() {
        return harga;
    }

    public void setHarga(double hargaBaru) {
        this.harga = validasiHarga(hargaBaru);
    }

    @Override
    public abstract String getKategori();

    @Override
    public abstract String tampilkanInfo();
}
