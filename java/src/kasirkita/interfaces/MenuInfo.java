package kasirkita.interfaces;

/**
 * Interface untuk semua item menu yang dapat dijual dan ditampilkan infonya.
 */
public interface MenuInfo {
    String getIdMenu();

    String getNama();

    double getHarga();

    String getKategori();

    String getGambar();

    String tampilkanInfo();
}
