package com.sladamos.core.clienterror.api;

import com.sladamos.core.clienterror.ClientError;
import java.util.Objects;
import org.springframework.stereotype.Component;

@Component
public class ClientErrorMapper {

    private static final int MESSAGE_CHARS = 2000;
    private static final int STACK_CHARS = 8000;
    private static final String UNKNOWN_PAGE = "an unknown page";

    public ClientError toCommand(ClientErrorRequest request) {
        String message = shortened(Objects.toString(request.message(), ""), MESSAGE_CHARS);
        String stack = shortened(Objects.toString(request.stack(), ""), STACK_CHARS);
        String page = Objects.toString(request.page(), UNKNOWN_PAGE);
        return new ClientError(message, stack, page);
    }

    private String shortened(String text, int limit) {
        return text.length() <= limit ? text : text.substring(0, limit) + "…";
    }
}
