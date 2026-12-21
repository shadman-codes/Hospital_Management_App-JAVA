package login;

import exceptions.LoginException;
import interfaces.Password;
import java.io.Serializable;
import java.security.*;
import java.util.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class AccountStore implements Password, Serializable {
    private static final long serialVersionUID = 1L;
    private record Entry(byte[] salt, byte[] hash) implements Serializable {}
    private final HashMap<String, Entry> entries = new HashMap<>();

    private static byte[] derive(char[] password, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(password, salt, 600_000, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Password hashing unavailable", e);
        } finally {
            spec.clearPassword();
        }
    }

    private static Entry create(char[] password) throws LoginException {
        if (password == null || password.length < 8)
            throw new LoginException("Use at least eight characters");
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        return new Entry(salt, derive(password, salt));
    }

    @Override
    public void setPassword(String id, char[] password) throws LoginException {
        if (entries.containsKey(id)) throw new LoginException("Account already exists");
        entries.put(id, create(password));
    }

    public void verify(String id, char[] password) throws LoginException {
        Entry entry = entries.get(id);
        if (entry == null || password == null ||
                !MessageDigest.isEqual(entry.hash(), derive(password, entry.salt())))
            throw new LoginException("Invalid ID or password");
    }

    public void replacePassword(String id, char[] replacement) throws LoginException {
        if (!entries.containsKey(id)) throw new LoginException("Account not found");
        entries.put(id, create(replacement));
    }

    @Override
    public void resetPassword(String id, char[] current, char[] replacement) throws LoginException {
        verify(id, current);
        entries.put(id, create(replacement));
    }

    public void activate(String request, String id) throws LoginException {
        if (!entries.containsKey(request) || entries.containsKey(id))
            throw new LoginException("Account cannot be activated");
        entries.put(id, entries.remove(request));
    }
}
