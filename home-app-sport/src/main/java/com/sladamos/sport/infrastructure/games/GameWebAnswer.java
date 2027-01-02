package com.sladamos.sport.infrastructure.games;

import java.time.Duration;

public record GameWebAnswer(int status, String body, Duration waitFor) {

    private static final int SUCCESS = 200;
    private static final int UNAUTHORIZED = 401;
    private static final int FORBIDDEN = 403;
    private static final int MISSING = 404;
    private static final int TOO_MANY = 429;

    public GameWebAnswer {
        waitFor = waitFor == null || waitFor.isNegative() ? Duration.ZERO : waitFor;
    }

    public boolean succeeded() {
        return status == SUCCESS;
    }

    public boolean refusedTheKey() {
        return status == UNAUTHORIZED || status == FORBIDDEN;
    }

    public boolean missing() {
        return status == MISSING;
    }

    public boolean tooMany() {
        return status == TOO_MANY;
    }
}
