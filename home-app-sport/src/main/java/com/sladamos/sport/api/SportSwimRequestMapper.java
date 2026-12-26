package com.sladamos.sport.api;

import com.sladamos.sport.api.request.PatchSwimRequest;
import com.sladamos.sport.api.request.PutSwimRequest;
import com.sladamos.sport.api.request.SwimEffortRequest;
import com.sladamos.sport.api.request.SwimPlaceRequest;
import com.sladamos.sport.application.swim.ChangeSwimCommand;
import com.sladamos.sport.application.swim.PutSwimCommand;
import com.sladamos.sport.domain.swim.SwimChanges;
import com.sladamos.sport.domain.swim.SwimDetails;
import com.sladamos.sport.domain.swim.SwimEffort;
import com.sladamos.sport.domain.swim.SwimId;
import com.sladamos.sport.domain.swim.SwimPlace;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class SportSwimRequestMapper {

    public PutSwimCommand putSwimCommand(SwimId id, PutSwimRequest request) {
        SwimPlace place =
                Optional.ofNullable(request.place()).map(this::placeOf).orElse(null);
        SwimEffort effort =
                Optional.ofNullable(request.effort()).map(this::effortOf).orElse(null);
        SwimDetails details = new SwimDetails(request.day(), place, effort, request.style(), request.note());
        return new PutSwimCommand(id, details);
    }

    public ChangeSwimCommand changeSwimCommand(SwimId id, PatchSwimRequest request) {
        SwimChanges changes = new SwimChanges(
                Optional.ofNullable(request.day()),
                Optional.ofNullable(request.place()).map(this::placeOf),
                Optional.ofNullable(request.effort()).map(this::effortOf),
                Optional.ofNullable(request.style()),
                Optional.ofNullable(request.note()));
        return new ChangeSwimCommand(id, changes);
    }

    private SwimPlace placeOf(SwimPlaceRequest request) {
        return new SwimPlace(request.name(), Optional.ofNullable(request.poolLength()));
    }

    private SwimEffort effortOf(SwimEffortRequest request) {
        int distance = Optional.ofNullable(request.distance()).orElse(0);
        int durationSeconds = Optional.ofNullable(request.durationSeconds()).orElse(0);
        return new SwimEffort(distance, durationSeconds);
    }
}
