package com.sladamos.book.domain.statistics;

import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.details.GenreId;
import java.util.Map;

public interface ReadingTimeSettingsRepository {

    ReadingPace pace();

    void changePace(ReadingPace pace);

    Map<Genre, ReadingFactor> chosenFactors();

    void changeFactor(GenreId genre, ReadingFactor factor);

    void resetFactor(GenreId genre);
}
