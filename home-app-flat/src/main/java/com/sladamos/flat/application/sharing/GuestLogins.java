package com.sladamos.flat.application.sharing;

public interface GuestLogins {

    boolean isAvailable();

    boolean isInvited();

    SharedDatabaseAddress invite();

    void takeBack();
}
