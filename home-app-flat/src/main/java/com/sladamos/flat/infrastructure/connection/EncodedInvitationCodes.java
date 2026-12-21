package com.sladamos.flat.infrastructure.connection;

import com.sladamos.flat.application.sharing.InvitationCodes;
import com.sladamos.flat.application.sharing.SharedDatabaseAddress;
import com.sladamos.flat.domain.exception.FlatRuleViolationException;
import java.util.Base64;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Component
public class EncodedInvitationCodes implements InvitationCodes {

    private final JsonMapper jsonMapper;

    public EncodedInvitationCodes(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    @Override
    public String write(SharedDatabaseAddress address) {
        byte[] json = jsonMapper.writeValueAsBytes(address);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(json);
    }

    @Override
    public SharedDatabaseAddress read(String code) {
        String written = code == null ? "" : code.replaceAll("\\s+", "");
        try {
            byte[] json = Base64.getUrlDecoder().decode(written);
            return jsonMapper.readValue(json, SharedDatabaseAddress.class);
        } catch (IllegalArgumentException | JacksonException exception) {
            throw new FlatRuleViolationException("flat.sharing.code");
        }
    }
}
