package com.sladamos.core.guest.infrastructure;

public interface SecretSeal {

    byte[] seal(byte[] secret);

    byte[] open(byte[] sealed);
}
