package com.sladamos.sport.application.trail;

import org.springframework.stereotype.Service;

@Service
public class SportMapSettingsService {

    private final MapSettingsSource mapSettingsSource;

    public SportMapSettingsService(MapSettingsSource mapSettingsSource) {
        this.mapSettingsSource = mapSettingsSource;
    }

    public MapSettingsView settings() {
        return mapSettingsSource.settings();
    }
}
