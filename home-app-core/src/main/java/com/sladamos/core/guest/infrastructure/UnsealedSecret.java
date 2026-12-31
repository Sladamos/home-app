package com.sladamos.core.guest.infrastructure;

/** Used only where Windows cannot seal, such as the build machines. */
public class UnsealedSecret implements SecretSeal {

    @Override
    public byte[] seal(byte[] secret) {
        return secret.clone();
    }

    @Override
    public byte[] open(byte[] sealed) {
        return sealed.clone();
    }
}
