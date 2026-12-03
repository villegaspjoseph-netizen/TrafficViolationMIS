import tvmis_villegas.security.PasswordHasher;

/** Offline unit tests for PasswordHasher (no database required). */
public class PasswordHasherTest {

    public static void main(String[] args) {
        PasswordHasher hasher = new PasswordHasher();

        String hash = hasher.hashPassword("admin123");

        // Format: salt:iterations:hexDigest
        String[] parts = hash.split(":");
        assertEqual(3, parts.length, "hash format has 3 parts");
        assertEqual("65536", parts[1], "iterations");

        assertTrue(hasher.verify("admin123", hash), "verify correct password");
        assertTrue(!hasher.verify("wrong", hash), "verify wrong password returns false");
        assertTrue(!hasher.verify(null, hash), "verify null password");
        assertTrue(!hasher.verify("admin123", null), "verify null stored hash");

        // Same password with a different salt must produce a different hash,
        // yet still verify.
        String hash2 = hasher.hashPassword("admin123");
        assertTrue(!hash.equals(hash2), "different salts produce different hashes");
        assertTrue(hasher.verify("admin123", hash2), "verify second hash");

        // Malformed stored hash must not verify.
        assertTrue(!hasher.verify("admin123", "not-a-hash"), "verify malformed hash returns false");

        System.out.println("PASSWORD_HASHER_TEST: PASS");
    }

    static void assertEqual(Object expected, Object actual, String msg) {
        if (!java.util.Objects.equals(expected, actual)) {
            throw new AssertionError("FAIL: " + msg + " expected=" + expected + " actual=" + actual);
        }
    }

    static void assertTrue(boolean cond, String msg) {
        if (!cond) throw new AssertionError("FAIL: " + msg);
    }
}
