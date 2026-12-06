package tvmis_villegas.security;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Password hashing for TVMIS.
 * Passwords are never stored as plain text.
 * Format stored in DB: salt:iterations:hexDigest  (SHA-256 with random salt)
 */
public class PasswordHasher {

    private static final String ALGORITHM = "SHA-256";
    private static final int ITERATIONS = 65536;
    private static final SecureRandom RANDOM = new SecureRandom();

    public String hashPassword(String plainPassword) {
        String salt = generateSalt();
        return hashPassword(plainPassword, salt);
    }

    public String hashPassword(String plainPassword, String salt) {
        try {
            byte[] saltBytes = Base64.getDecoder().decode(salt);
            MessageDigest md = MessageDigest.getInstance(ALGORITHM);
            md.reset();
            md.update(saltBytes);
            byte[] hash = md.digest(plainPassword.getBytes("UTF-8"));
            return salt + ":" + ITERATIONS + ":" + Base64.getEncoder().encodeToString(hash);
        } catch (Exception e) {
            throw new RuntimeException("Password hashing failed", e);
        }
    }

    public String generateSalt() {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    public boolean verify(String plainPassword, String storedHash) {
        if (plainPassword == null || storedHash == null) {
            return false;
        }
        String[] parts = storedHash.split(":");
        if (parts.length != 3) {
            return false;
        }
        try {
            String salt = parts[0];
            MessageDigest md = MessageDigest.getInstance(ALGORITHM);
            md.reset();
            md.update(Base64.getDecoder().decode(salt));
            byte[] hash = md.digest(plainPassword.getBytes("UTF-8"));
            String computed = salt + ":" + ITERATIONS + ":" + Base64.getEncoder().encodeToString(hash);
            return slowEquals(computed, storedHash);
        } catch (Exception e) {
            return false;
        }
    }

    private boolean slowEquals(String a, String b) {
        if (a.length() != b.length()) {
            return false;
        }
        int result = 0;
        for (int i = 0; i < a.length(); i++) {
            result |= a.charAt(i) ^ b.charAt(i);
        }
        return result == 0;
    }
}
