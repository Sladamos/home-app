package com.sladamos.book.application.scanner;

import java.nio.charset.StandardCharsets;

public class TextPairingCodePicture implements PairingCodePicture {

    @Override
    public byte[] pngOf(String pairingCode) {
        return pairingCode.getBytes(StandardCharsets.UTF_8);
    }
}
