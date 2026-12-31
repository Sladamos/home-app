package com.sladamos.core.guest.application;

public interface GuestCodes {

    String write(GuestCode code);

    GuestCode read(String written);
}
