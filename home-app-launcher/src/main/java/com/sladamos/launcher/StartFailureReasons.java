package com.sladamos.launcher;

import java.net.ConnectException;
import java.net.NoRouteToHostException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

public class StartFailureReasons {

    private static final int MAX_CAUSES = 30;
    private static final Set<Class<? extends Throwable>> NETWORK_FAILURES = Set.of(
            ConnectException.class,
            NoRouteToHostException.class,
            SocketTimeoutException.class,
            UnknownHostException.class);
    private static final List<String> SLEEPING_CLOUD_MESSAGES =
            List.of("Tenant or user not found", "Circuit breaker open", "The connection attempt failed");

    public StartFailureReason reasonOf(Throwable failure) {
        boolean unreachable = Stream.iterate(failure, Objects::nonNull, Throwable::getCause)
                .limit(MAX_CAUSES)
                .anyMatch(this::meansUnreachableDatabase);
        return unreachable ? StartFailureReason.CLOUD_UNREACHABLE : StartFailureReason.UNKNOWN;
    }

    private boolean meansUnreachableDatabase(Throwable cause) {
        String message = Objects.requireNonNullElse(cause.getMessage(), "");
        boolean networkFailure = NETWORK_FAILURES.contains(cause.getClass());
        return networkFailure || SLEEPING_CLOUD_MESSAGES.stream().anyMatch(message::contains);
    }
}
