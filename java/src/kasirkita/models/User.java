package kasirkita.models;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import kasirkita.interfaces.Autentikasi;

/**
 * Kelas abstrak pengguna sistem (Abstraksi). Password disimpan sebagai hash
 * PBKDF2.
 */
public abstract class User implements Autentikasi {
    private static final int ITERATIONS = 100_000;
    private static final int KEY_LENGTH = 256;

    protected final String userId;
    protected final String nama;
    protected final String username;
    private final byte[] salt;
    private final byte[] passwordHash;

    public User(String userId, String nama, String username, String password) {
        if (username == null || username.trim().isEmpty() || password == null || password.isEmpty()) {
            throw new IllegalArgumentException("Username dan password tidak boleh kosong.");
        }
        this.userId = userId;
        this.nama = nama;
        this.username = username.trim();
        this.salt = new byte[16];
        new SecureRandom().nextBytes(this.salt);
        this.passwordHash = hash(password, this.salt);
    }

    protected User(String userId, String nama, String username, byte[] salt, byte[] passwordHash) {
        this.userId = userId;
        this.nama = nama;
        this.username = username;
        this.salt = salt.clone();
        this.passwordHash = passwordHash.clone();
    }

    public byte[] getSalt() {
        return salt.clone();
    }

    public byte[] getPasswordHash() {
        return passwordHash.clone();
    }

    private static byte[] hash(String password, byte[] salt) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH);
            SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return skf.generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("Gagal melakukan hashing password.", e);
        }
    }

    @Override
    public String getUserId() {
        return userId;
    }

    @Override
    public String getNama() {
        return nama;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean verifikasiLogin(String password) {
        if (password == null) {
            return false;
        }
        return MessageDigest.isEqual(hash(password, this.salt), this.passwordHash);
    }

    @Override
    public abstract String roleInfo();

    @Override
    public abstract String getRole();
}
