package com.sladamos.core.clienterror;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class ClientErrorService {

    private static final Logger LOGGER = LoggerFactory.getLogger(ClientErrorService.class);

    public void report(ClientError clientError) {
        LOGGER.warn("Browser error on {}: {}\n{}", clientError.page(), clientError.message(), clientError.stack());
    }
}
