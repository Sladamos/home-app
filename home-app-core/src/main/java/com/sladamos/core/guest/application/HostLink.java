package com.sladamos.core.guest.application;

public interface HostLink {

    boolean answers(GuestAddress address);

    void use(GuestCode code);

    void drop();

    HostState state();
}
