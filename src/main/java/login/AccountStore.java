package login;

import exceptions.LoginException;
import interfaces.Password;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;

public final class AccountStore implements Password, Serializable {
    private final ArrayList<String> ids = new ArrayList<>();
    private final ArrayList<char[]> passwords = new ArrayList<>();

    private char[] copyPassword(char[] password) throws LoginException {
        if (password == null || password.length < 8)
            throw new LoginException("Use at least eight characters");
        return Arrays.copyOf(password, password.length);
    }

    @Override
    public void setPassword(String id, char[] password) throws LoginException {
        if (ids.contains(id)) throw new LoginException("Account already exists");
        char[] copy = copyPassword(password);
        ids.add(id);
        passwords.add(copy);
    }

    public void verify(String id, char[] password) throws LoginException {
        int index = ids.indexOf(id);
        if (index == -1 || !Arrays.equals(passwords.get(index), password))
            throw new LoginException("Invalid ID or password");
    }

    public void replacePassword(String id, char[] replacement) throws LoginException {
        int index = ids.indexOf(id);
        if (index == -1) throw new LoginException("Account not found");
        passwords.set(index, copyPassword(replacement));
    }

    @Override
    public void resetPassword(String id, char[] current, char[] replacement) throws LoginException {
        verify(id, current);
        replacePassword(id, replacement);
    }

    public void activate(String request, String id) throws LoginException {
        int index = ids.indexOf(request);
        if (index == -1 || ids.contains(id)) throw new LoginException("Account cannot be activated");
        ids.set(index, id);
    }
}
