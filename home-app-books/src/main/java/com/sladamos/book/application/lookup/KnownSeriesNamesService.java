package com.sladamos.book.application.lookup;

import com.sladamos.book.domain.series.Series;
import com.sladamos.book.domain.series.SeriesName;
import com.sladamos.book.domain.series.SeriesRepository;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class KnownSeriesNamesService {

    private static final String LAST_VOWEL = "[aeiouyąęó]$";

    private final SeriesRepository seriesRepository;

    public KnownSeriesNamesService(SeriesRepository seriesRepository) {
        this.seriesRepository = seriesRepository;
    }

    public FoundSeries named(FoundSeries found) {
        String foundStem = stemOf(found.name());
        List<Series> sameStem = seriesRepository.all().stream()
                .filter(series -> stemOf(series.name().value()).equals(foundStem))
                .toList();
        if (sameStem.size() != 1) {
            return found;
        }
        return new FoundSeries(sameStem.getFirst().name().value(), found.part());
    }

    private String stemOf(String name) {
        SeriesName seriesName = new SeriesName(name);
        return seriesName.key().replaceAll(LAST_VOWEL, "");
    }
}
