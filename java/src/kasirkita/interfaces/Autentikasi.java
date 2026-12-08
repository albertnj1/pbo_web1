package kasirkita.interfaces;

/**
 * Interface untuk pengguna sistem yang memiliki kredensial dan peran (role).
 */
public interface Autentikasi {
    String getUserId();

    String getNama();

    String getUsername();

    boolean verifikasiLogin(String password);

    String getRole();

    String roleInfo();
}
