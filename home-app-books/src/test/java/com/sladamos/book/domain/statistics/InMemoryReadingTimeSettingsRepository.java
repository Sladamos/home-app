package com.sladamos.book.domain.statistics;

import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.details.GenreId;
import java.util.HashMap;
import java.util.Map;

public class InMemoryReadingTimeSettingsRepository implements ReadingTimeSettingsRepository {

    private final GenreNames genreNames;

    private final Map<GenreId, ReadingFactor> factors = new HashMap<>();

    private ReadingPace pace = ReadingPace.AVERAGE;

    public InMemoryReadingTimeSettingsRepository(GenreNames genreNames) {
        this.genreNames = genreNames;
    }

    @Override
    public ReadingPace pace() {
        return pace;
    }

    @Override
    public void changePace(ReadingPace pace) {
        this.pace = pace;
    }

    @Override
    public Map<Genre, ReadingFactor> chosenFactors() {
        Map<Genre, ReadingFactor> chosen = new HashMap<>();
        factors.forEach((id, factor) -> chosen.put(genreNames.nameOf(id), factor));
        return chosen;
    }

    @Override
    public void changeFactor(GenreId genre, ReadingFactor factor) {
        factors.put(genre, factor);
    }

    @Override
    public void resetFactor(GenreId genre) {
        factors.remove(genre);
    }
}
