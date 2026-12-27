package com.sladamos.sport.infrastructure.maps;

import com.sladamos.sport.application.trail.MapLayerView;
import com.sladamos.sport.application.trail.MapSettingsSource;
import com.sladamos.sport.application.trail.MapSettingsView;
import org.springframework.stereotype.Component;

@Component
public class ConfiguredMapSettings implements MapSettingsSource {

    private final SportMapProperties sportMapProperties;

    public ConfiguredMapSettings(SportMapProperties sportMapProperties) {
        this.sportMapProperties = sportMapProperties;
    }

    @Override
    public MapSettingsView settings() {
        return new MapSettingsView(
                viewOf(sportMapProperties.street()),
                viewOf(sportMapProperties.topographic()),
                viewOf(sportMapProperties.hikingTrails()),
                viewOf(sportMapProperties.cyclingTrails()),
                viewOf(sportMapProperties.seaMarks()),
                sportMapProperties.windAddress());
    }

    private MapLayerView viewOf(SportMapLayer layer) {
        return new MapLayerView(layer.address(), layer.attribution(), layer.maxZoom());
    }
}
