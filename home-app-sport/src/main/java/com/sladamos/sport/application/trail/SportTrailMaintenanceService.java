package com.sladamos.sport.application.trail;

import org.springframework.stereotype.Service;

@Service
public class SportTrailMaintenanceService {

    private final SportTripTrashService sportTripTrashService;
    private final SportRouteTrashService sportRouteTrashService;
    private final SportTrackService sportTrackService;

    public SportTrailMaintenanceService(
            SportTripTrashService sportTripTrashService,
            SportRouteTrashService sportRouteTrashService,
            SportTrackService sportTrackService) {
        this.sportTripTrashService = sportTripTrashService;
        this.sportRouteTrashService = sportRouteTrashService;
        this.sportTrackService = sportTrackService;
    }

    public void tidy() {
        sportTripTrashService.purgeExpired();
        sportRouteTrashService.purgeExpired();
        sportTrackService.removeUnused();
    }
}
