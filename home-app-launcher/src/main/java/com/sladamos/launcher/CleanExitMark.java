package com.sladamos.launcher;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationListener;
import org.springframework.context.event.ContextClosedEvent;

public class CleanExitMark implements ApplicationListener<ContextClosedEvent> {

    private static final Logger LOGGER = LoggerFactory.getLogger(CleanExitMark.class);

    private final RunMarker runMarker;

    public CleanExitMark(RunMarker runMarker) {
        this.runMarker = runMarker;
    }

    @Override
    public void onApplicationEvent(ContextClosedEvent event) {
        try {
            runMarker.clear();
        } catch (RuntimeException failure) {
            LOGGER.warn("Could not mark a clean exit", failure);
        }
    }
}
