package com.sladamos.flat.application.flat;

import com.sladamos.flat.domain.flat.FlatId;
import com.sladamos.flat.domain.photo.FlatPhoto;
import com.sladamos.flat.domain.rating.Rating;
import com.sladamos.flat.domain.visit.VisitCheck;
import java.util.List;

public record FlatAttachments(
        List<Rating> ratings, List<VisitCheck> checks, List<FlatPhoto> photos, List<FlatId> plannedFlats) {

    public FlatAttachments of(FlatId flatId) {
        return new FlatAttachments(
                ratings.stream()
                        .filter(rating -> rating.flatId().equals(flatId))
                        .toList(),
                checks.stream()
                        .filter(check -> check.id().flatId().equals(flatId))
                        .toList(),
                photos.stream().filter(photo -> photo.flatId().equals(flatId)).toList(),
                plannedFlats.stream().filter(flatId::equals).toList());
    }
}
