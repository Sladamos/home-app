package com.sladamos.flat.domain.rating;

import com.sladamos.flat.domain.flat.FlatId;
import com.sladamos.flat.domain.person.Person;

public record Rating(FlatId flatId, Person person, Stars stars) {}
