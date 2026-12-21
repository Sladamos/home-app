package com.sladamos.flat.application.flat;

import com.sladamos.flat.domain.flat.FlatId;
import com.sladamos.flat.domain.rating.Stars;

public record RateFlatCommand(FlatId flatId, Stars stars) {}
