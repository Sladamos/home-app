package com.sladamos.sport.application.swim;

import com.sladamos.sport.domain.swim.Swim;
import com.sladamos.sport.domain.swim.SwimDetails;
import com.sladamos.sport.domain.swim.SwimEffort;
import com.sladamos.sport.domain.swim.SwimPlace;
import com.sladamos.sport.domain.trash.TrashMark;
import org.springframework.stereotype.Component;

@Component
public class SwimViewMapper {

    public SwimView viewOf(Swim swim) {
        SwimDetails details = swim.details();
        SwimPlaceView place = placeViewOf(details.place());
        SwimEffortView effort = effortViewOf(details.effort());
        return new SwimView(swim.id().value(), details.day(), place, effort, details.style(), details.note());
    }

    public TrashedSwimView trashedViewOf(Swim swim) {
        SwimDetails details = swim.details();
        TrashMark trash = swim.trash();
        SwimPlaceView place = placeViewOf(details.place());
        SwimEffortView effort = effortViewOf(details.effort());
        return new TrashedSwimView(
                swim.id().value(),
                details.day(),
                place,
                effort,
                details.style(),
                trash.trashedOn().orElseThrow(),
                trash.purgedOn().orElseThrow());
    }

    private SwimPlaceView placeViewOf(SwimPlace place) {
        return new SwimPlaceView(place.name(), place.poolLength().orElse(null));
    }

    private SwimEffortView effortViewOf(SwimEffort effort) {
        return new SwimEffortView(effort.distance(), effort.durationSeconds());
    }
}
