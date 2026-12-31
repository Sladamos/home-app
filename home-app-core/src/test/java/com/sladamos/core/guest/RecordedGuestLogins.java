package com.sladamos.core.guest;

import com.sladamos.core.guest.application.GuestAddress;
import com.sladamos.core.guest.application.GuestLogins;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class RecordedGuestLogins implements GuestLogins {

    private final boolean available;
    private final Map<String, String> passwords = new HashMap<>();
    private final Set<String> blocked = new HashSet<>();
    private final Map<String, Set<String>> roles = new HashMap<>();
    private int madePasswords;

    public RecordedGuestLogins(boolean available) {
        this.available = available;
    }

    @Override
    public boolean isAvailable() {
        return available;
    }

    @Override
    public String open(String login) {
        roles.putIfAbsent(login, new HashSet<>());
        return newPassword(login);
    }

    @Override
    public String newPassword(String login) {
        madePasswords++;
        String password = "password-" + madePasswords;
        passwords.put(login, password);
        return password;
    }

    @Override
    public void block(String login) {
        blocked.add(login);
    }

    @Override
    public void unblock(String login) {
        blocked.remove(login);
    }

    @Override
    public void share(String login, String role) {
        roles.get(login).add(role);
    }

    @Override
    public void unshare(String login, String role) {
        roles.get(login).remove(role);
    }

    @Override
    public void close(String login) {
        passwords.remove(login);
        roles.remove(login);
        blocked.remove(login);
    }

    @Override
    public GuestAddress addressOf(String login, String password) {
        return new GuestAddress("db.example.com", 6543, "postgres", login + ".project", password);
    }

    public Set<String> logins() {
        return passwords.keySet();
    }

    public Optional<String> passwordOf(String login) {
        return Optional.ofNullable(passwords.get(login));
    }

    public boolean canLogIn(String login) {
        return passwords.containsKey(login) && !blocked.contains(login);
    }

    public Set<String> rolesOf(String login) {
        return Set.copyOf(roles.getOrDefault(login, Set.of()));
    }

    public int madePasswords() {
        return madePasswords;
    }
}
