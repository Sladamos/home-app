package com.sladamos.core.guest.infrastructure;

import com.sladamos.core.guest.application.GuestCode;
import com.sladamos.core.guest.application.GuestCodes;
import com.sladamos.core.guest.application.GuestRuleViolationException;
import java.util.Base64;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

public class EncodedGuestCodes implements GuestCodes {

    private final JsonMapper jsonMapper;

    public EncodedGuestCodes(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    @Override
    public String write(GuestCode code) {
        byte[] json = jsonMapper.writeValueAsBytes(code);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(json);
    }

    @Override
    public GuestCode read(String written) {
        String compact = written == null ? "" : written.replaceAll("\\s+", "");
        try {
            byte[] json = Base64.getUrlDecoder().decode(compact);
            GuestCode code = jsonMapper.readValue(json, GuestCode.class);
            if (code == null) {
                throw new GuestRuleViolationException("guests.code");
            }
            return code;
        } catch (IllegalArgumentException | JacksonException exception) {
            throw new GuestRuleViolationException("guests.code");
        }
    }
}
