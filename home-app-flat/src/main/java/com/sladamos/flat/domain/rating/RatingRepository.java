package com.sladamos.flat.domain.rating;

import java.util.List;

public interface RatingRepository {

    List<Rating> all();

    void save(Rating rating);
}
