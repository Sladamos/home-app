package com.sladamos.core.guest.infrastructure;

import com.sladamos.core.guest.application.GuestCode;
import com.sladamos.core.guest.application.GuestCodes;
import tools.jackson.databind.json.JsonMapper;


public class EncodedGuestCodes implements GuestCodes {

    public EncodedGuestCodes(JsonMapper jsonMapper) {}

    @Override
    public String write(GuestCode code) {
        throw new UnsupportedOperationException();
    }

    @Override
    public GuestCode read(String written) {
        throw new UnsupportedOperationException();
    }
}
