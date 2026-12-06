package com.sladamos.launcher;

import org.springframework.context.ApplicationListener;
import org.springframework.context.event.ContextClosedEvent;

public class CleanExitMark implements ApplicationListener<ContextClosedEvent> {

    private final RunMarker runMarker;

    public CleanExitMark(RunMarker runMarker) {
        this.runMarker = runMarker;
    }

    @Override
    public void onApplicationEvent(ContextClosedEvent event) {
        runMarker.clear();
    }
}
