package crypto.controller;

import it.richkmeli.jframework.crypto.controller.PasswordManager;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

public class PasswordManagerTest {

    @Test
    public void pbkdf2HashVerifiesAndRejectsWrongPassword() {
        String stored = PasswordManager.hashPassword("correct horse battery staple");
        assertTrue(stored.startsWith("pbkdf2-sha256$600000$"));
        assertTrue(PasswordManager.verifyPassword("correct horse battery staple", stored));
        assertFalse(PasswordManager.verifyPassword("wrong password", stored));
        assertFalse(PasswordManager.needsRehash(stored));
    }

    @Test
    public void pbkdf2HashesUseRandomSalt() {
        String first = PasswordManager.hashPassword("same-password");
        String second = PasswordManager.hashPassword("same-password");
        assertNotEquals(first, second);
        assertTrue(PasswordManager.verifyPassword("same-password", first));
        assertTrue(PasswordManager.verifyPassword("same-password", second));
    }

    @Test
    @SuppressWarnings("deprecation")
    public void legacyUnsaltedHashStillVerifiesAndNeedsRehash() {
        String stored = PasswordManager.hashPassword("legacy-password", false);
        assertTrue(PasswordManager.verifyPassword("legacy-password", stored));
        assertFalse(PasswordManager.verifyPassword("other-password", stored));
        assertTrue(PasswordManager.needsRehash(stored));
    }

    @Test
    @SuppressWarnings("deprecation")
    public void legacySaltedHashStillVerifiesAndNeedsRehash() {
        String stored = PasswordManager.hashPassword("legacy-password", true);
        assertTrue(PasswordManager.verifyPassword("legacy-password", stored));
        assertFalse(PasswordManager.verifyPassword("other-password", stored));
        assertTrue(PasswordManager.needsRehash(stored));
    }

    @Test
    @SuppressWarnings("deprecation")
    public void legacyLoginProtocolStillVerifies() {
        String dbHash = PasswordManager.hashPassword("login-password", false);
        String loginHash = PasswordManager.hashPassword("login-password", true);
        assertTrue(PasswordManager.verifyLegacyLoginHash(dbHash, loginHash));
    }

    @Test
    public void malformedStoredHashesAreRejected() {
        assertFalse(PasswordManager.verifyPassword("password", null));
        assertFalse(PasswordManager.verifyPassword("password", ""));
        assertFalse(PasswordManager.verifyPassword("password", "not-base64!!"));
        assertFalse(PasswordManager.verifyPassword("password", "pbkdf2-sha256$abc$x$y"));
        assertFalse(PasswordManager.verifyPassword("password", "pbkdf2-sha256$600000$!!$!!"));
        assertTrue(PasswordManager.needsRehash(null));
        assertTrue(PasswordManager.needsRehash("pbkdf2-sha256$1000$c2FsdA$aGFzaA"));
    }
}
