package com.sladamos.trips.domain.place;

import com.sladamos.trips.domain.person.PersonId;

public record Wish(PlaceId placeId, PersonId personId, WishMarks marks) {}
