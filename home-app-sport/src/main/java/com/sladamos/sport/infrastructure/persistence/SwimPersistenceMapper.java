package com.sladamos.sport.infrastructure.persistence;

import com.sladamos.sport.domain.swim.Swim;
import com.sladamos.sport.domain.swim.SwimDetails;
import com.sladamos.sport.domain.swim.SwimEffort;
import com.sladamos.sport.domain.swim.SwimId;
import com.sladamos.sport.domain.swim.SwimPlace;
import com.sladamos.sport.domain.trash.TrashMark;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class SwimPersistenceMapper {

    public Swim toSwim(SwimJpaEntity entity) {
        SwimPlace place = new SwimPlace(entity.getPlace(), Optional.ofNullable(entity.getPoolLengthMetres()));
        SwimEffort effort = new SwimEffort(entity.getDistanceMetres(), entity.getDurationSeconds());
        SwimDetails details = new SwimDetails(entity.getSwumOn(), place, effort, entity.getStyle(), entity.getNote());
        TrashMark trash = new TrashMark(Optional.ofNullable(entity.getTrashedOn()));
        return new Swim(new SwimId(entity.getId()), details, trash);
    }

    public void copy(Swim swim, SwimJpaEntity entity) {
        SwimDetails details = swim.details();
        entity.setSwumOn(details.day());
        entity.setPlace(details.place().name());
        entity.setPoolLengthMetres(details.place().poolLength().orElse(null));
        entity.setDistanceMetres(details.effort().distance());
        entity.setDurationSeconds(details.effort().durationSeconds());
        entity.setStyle(details.style());
        entity.setNote(details.note());
        entity.setTrashedOn(swim.trash().trashedOn().orElse(null));
    }
}
