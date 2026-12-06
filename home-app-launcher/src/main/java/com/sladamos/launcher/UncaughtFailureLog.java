package com.sladamos.launcher;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class UncaughtFailureLog implements Thread.UncaughtExceptionHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(UncaughtFailureLog.class);

    @Override
    public void uncaughtException(Thread thread, Throwable failure) {
        LOGGER.error("Thread {} stopped with an uncaught failure", thread.getName(), failure);
    }
}
