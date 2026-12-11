package it.richkmeli.jframework.crypto.controller;

import it.richkmeli.jframework.crypto.algorithm.SHA256;
import it.richkmeli.jframework.util.RandomStringGenerator;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Password hashing for storage.
 *
 * <p>New hashes use PBKDF2WithHmacSHA256 with a 128-bit random salt and are
 * stored in the versioned format
 * {@code pbkdf2-sha256$<iterations>$<base64url salt>$<base64url hash>}.
 *
 * <p>{@link #verifyPassword(String, String)} also accepts the two legacy
 * storage formats so existing databases keep working: the unsalted
 * {@code base64url("000000000" + sha256(password))} format and the salted
 * {@code base64url(salt9 + sha256(sha256(password) + salt9))} format.
 * Callers should rehash on successful login when
 * {@link #needsRehash(String)} returns true.
 */
public class PasswordManager {

    private static final String FORMAT_PREFIX = "pbkdf2-sha256";
    private static final int ITERATIONS = 600_000;
    private static final int SALT_LENGTH_BYTES = 16;
    private static final int KEY_LENGTH_BITS = 256;
    private static final int LEGACY_SALT_LENGTH = 9;
    private static final String LEGACY_UNSALTED_PLACEHOLDER = "000000000";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    /**
     * Hashes a plaintext password for storage using PBKDF2WithHmacSHA256.
     */
    public static String hashPassword(String password) {
        if (password == null) {
            throw new IllegalArgumentException("password must not be null");
        }
        byte[] salt = new byte[SALT_LENGTH_BYTES];
        SECURE_RANDOM.nextBytes(salt);
        byte[] hash = pbkdf2(password, salt, ITERATIONS);
        Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
        return FORMAT_PREFIX + "$" + ITERATIONS + "$"
                + encoder.encodeToString(salt) + "$"
                + encoder.encodeToString(hash);
    }

    /**
     * Verifies a plaintext password against a stored hash in the current
     * PBKDF2 format or in one of the legacy storage formats.
     *
     * @return false for a wrong password and for malformed stored hashes
     */
    public static boolean verifyPassword(String password, String storedHash) {
        if (password == null || storedHash == null) {
            return false;
        }
        if (storedHash.startsWith(FORMAT_PREFIX + "$")) {
            return verifyPbkdf2(password, storedHash);
        }
        return verifyLegacy(password, storedHash);
    }

    /**
     * Returns true when the stored hash uses a legacy format or weaker
     * PBKDF2 parameters than the current ones and should be replaced after
     * a successful login.
     */
    public static boolean needsRehash(String storedHash) {
        if (storedHash == null || !storedHash.startsWith(FORMAT_PREFIX + "$")) {
            return true;
        }
        String[] parts = storedHash.split("\\$", -1);
        if (parts.length != 4) {
            return true;
        }
        try {
            return Integer.parseInt(parts[1]) < ITERATIONS;
        } catch (NumberFormatException e) {
            return true;
        }
    }

    private static boolean verifyPbkdf2(String password, String storedHash) {
        String[] parts = storedHash.split("\\$", -1);
        if (parts.length != 4) {
            return false;
        }
        try {
            int iterations = Integer.parseInt(parts[1]);
            if (iterations <= 0) {
                return false;
            }
            byte[] salt = Base64.getUrlDecoder().decode(parts[2]);
            byte[] expected = Base64.getUrlDecoder().decode(parts[3]);
            if (salt.length == 0 || expected.length == 0) {
                return false;
            }
            byte[] actual = pbkdf2(password, salt, iterations);
            return MessageDigest.isEqual(expected, actual);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static boolean verifyLegacy(String password, String storedHash) {
        String decoded;
        try {
            decoded = new String(Base64.getUrlDecoder().decode(storedHash), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            return false;
        }
        if (decoded.length() <= LEGACY_SALT_LENGTH) {
            return false;
        }
        String salt = decoded.substring(0, LEGACY_SALT_LENGTH);
        String storedDigest = decoded.substring(LEGACY_SALT_LENGTH);
        String computedDigest = LEGACY_UNSALTED_PLACEHOLDER.equals(salt)
                ? SHA256.hash(password)
                : SHA256.hash(SHA256.hash(password) + salt);
        return MessageDigest.isEqual(
                storedDigest.getBytes(StandardCharsets.UTF_8),
                computedDigest.getBytes(StandardCharsets.UTF_8));
    }

    private static byte[] pbkdf2(String password, byte[] salt, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, KEY_LENGTH_BITS);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("PBKDF2WithHmacSHA256 is not available", e);
        } finally {
            spec.clearPassword();
        }
    }

    /**
     * Legacy login-protocol hash. The salted variant was sent by clients at
     * login time instead of the plaintext password.
     *
     * @deprecated store passwords with {@link #hashPassword(String)} and
     * verify them with {@link #verifyPassword(String, String)}
     */
    @Deprecated
    public static String hashPassword(String password, boolean saltEnabled) {
        String saltS;
        String hashedPassword;
        if (saltEnabled) {
            saltS = RandomStringGenerator.generateAlphanumericString(LEGACY_SALT_LENGTH);
            hashedPassword = SHA256.hash(SHA256.hash(password) + saltS);
        } else {
            saltS = LEGACY_UNSALTED_PLACEHOLDER;
            hashedPassword = SHA256.hash(password);
        }
        String out = saltS + hashedPassword;
        return Base64.getUrlEncoder().encodeToString(out.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Legacy login-protocol verification: the stored database hash against
     * the salted hash sent by the client at login time.
     *
     * @deprecated use {@link #verifyPassword(String, String)} with the
     * plaintext password received over a secure channel
     */
    @Deprecated
    public static boolean verifyLegacyLoginHash(String hashedPassword, String hashedSaltPassword) {
        if (hashedPassword == null || hashedSaltPassword == null) {
            return false;
        }
        String decodedHashedPassword;
        String decodedHashedSaltPassword;
        try {
            decodedHashedPassword = new String(
                    Base64.getUrlDecoder().decode(hashedPassword), StandardCharsets.UTF_8);
            decodedHashedSaltPassword = new String(
                    Base64.getUrlDecoder().decode(hashedSaltPassword), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            return false;
        }
        if (decodedHashedPassword.length() <= LEGACY_SALT_LENGTH
                || decodedHashedSaltPassword.length() <= LEGACY_SALT_LENGTH) {
            return false;
        }
        String salt = decodedHashedSaltPassword.substring(0, LEGACY_SALT_LENGTH);
        String hashSP = decodedHashedSaltPassword.substring(LEGACY_SALT_LENGTH);
        String hashP = decodedHashedPassword.substring(LEGACY_SALT_LENGTH);
        String hp = SHA256.hash(hashP + salt);
        return MessageDigest.isEqual(
                hashSP.getBytes(StandardCharsets.UTF_8),
                hp.getBytes(StandardCharsets.UTF_8));
    }
}
