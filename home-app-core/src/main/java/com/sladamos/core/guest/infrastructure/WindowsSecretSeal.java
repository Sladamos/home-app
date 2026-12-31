package com.sladamos.core.guest.infrastructure;

import com.sun.jna.platform.win32.Crypt32Util;

/** Only the same Windows user on the same computer can open what is sealed here. */
public class WindowsSecretSeal implements SecretSeal {

    @Override
    public byte[] seal(byte[] secret) {
        return Crypt32Util.cryptProtectData(secret);
    }

    @Override
    public byte[] open(byte[] sealed) {
        return Crypt32Util.cryptUnprotectData(sealed);
    }
}
