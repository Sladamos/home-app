package com.sladamos.flat.application.flat;

import com.sladamos.flat.domain.flat.FlatCosts;
import com.sladamos.flat.domain.flat.FlatDetails;
import com.sladamos.flat.domain.flat.FlatFeatures;
import com.sladamos.flat.domain.flat.FlatId;
import com.sladamos.flat.domain.flat.FlatStatus;
import java.time.LocalDateTime;
import java.util.Optional;

public record PutFlatCommand(
        FlatId id,
        FlatDetails details,
        FlatCosts costs,
        FlatFeatures features,
        FlatStatus status,
        Optional<LocalDateTime> visitAt) {}
