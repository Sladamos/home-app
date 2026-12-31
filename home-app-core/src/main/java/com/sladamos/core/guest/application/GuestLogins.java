package com.sladamos.core.guest.application;

public interface GuestLogins {

    boolean isAvailable();

    String open(String login);

    String newPassword(String login);

    void block(String login);

    void unblock(String login);

    void share(String login, String role);

    void unshare(String login, String role);

    void close(String login);

    GuestAddress addressOf(String login, String password);
}
