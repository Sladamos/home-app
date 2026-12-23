package com.sladamos.book.application.lookup;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import org.springframework.stereotype.Service;

@Service
public class EditionMergerService {

    private static final int MAX_DESCRIPTION = 300;

    private static final String ELLIPSIS = "…";

    private static final String TAGS = "<[^>]*>";

    private final GenreTranslationService genreTranslationService;
    private final KnownSeriesNamesService knownSeriesNamesService;
    private final SeriesInTitles seriesInTitles = new SeriesInTitles();
    private final PublisherNames publisherNames = new PublisherNames();

    public EditionMergerService(
            GenreTranslationService genreTranslationService, KnownSeriesNamesService knownSeriesNamesService) {
        this.genreTranslationService = genreTranslationService;
        this.knownSeriesNamesService = knownSeriesNamesService;
    }

    public EditionProposal merge(List<SourceEdition> found, List<CoverOption> covers) {
        List<FoundEdition> sorted = found.stream()
                .sorted(Comparator.comparing(SourceEdition::source))
                .map(SourceEdition::edition)
                .toList();
        List<FoundEdition> editions = seriesInTitles.separated(sorted);
        return new EditionProposal(
                distinctTexts(editions, FoundEdition::title),
                first(editions, FoundEdition::volume).orElse(null),
                first(editions, edition -> edition.authors().isEmpty() ? null : edition.authors())
                        .orElse(List.of()),
                distinctTexts(editions, this::shortPublisher),
                distinct(editions, FoundEdition::publicationYear),
                first(editions, FoundEdition::publicationDate).orElse(null),
                distinct(editions, FoundEdition::pageCount),
                first(editions, FoundEdition::language).orElse(null),
                first(editions, FoundEdition::binding).orElse(null),
                seriesOf(editions),
                genreTranslationService.translate(editions.stream()
                        .flatMap(edition -> edition.genres().stream())
                        .toList()),
                first(editions, FoundEdition::description)
                        .map(this::plainText)
                        .filter(text -> !text.isEmpty())
                        .map(this::shortened)
                        .orElse(null),
                covers);
    }

    public EditionTitle titleOf(List<SourceEdition> found) {
        EditionProposal proposal = merge(found, List.of());
        String title = proposal.titles().stream().findFirst().orElse("");
        String author = proposal.authors().stream().findFirst().orElse("");
        return new EditionTitle(title, author);
    }

    private String shortPublisher(FoundEdition edition) {
        String publisher = edition.publisher();
        return publisher == null ? null : publisherNames.shortened(publisher);
    }

    private String plainText(String html) {
        return html.replaceAll(TAGS, " ")
                .replace("&nbsp;", " ")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&amp;", "&")
                .replaceAll("\\s+", " ")
                .strip();
    }

    private <T> Optional<T> first(List<FoundEdition> editions, Function<FoundEdition, T> field) {
        return editions.stream().map(field).filter(Objects::nonNull).findFirst();
    }

    private <T> List<T> distinct(List<FoundEdition> editions, Function<FoundEdition, T> field) {
        return editions.stream().map(field).filter(Objects::nonNull).distinct().toList();
    }

    private List<String> distinctTexts(List<FoundEdition> editions, Function<FoundEdition, String> field) {
        List<String> texts = new ArrayList<>();
        List<String> keys = new ArrayList<>();
        editions.stream().map(field).filter(Objects::nonNull).forEach(text -> {
            String key = keyOf(text);
            if (!key.isEmpty() && !keys.contains(key)) {
                keys.add(key);
                texts.add(text);
            }
        });
        return texts;
    }

    private String keyOf(String text) {
        return text.strip().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    private FoundSeries seriesOf(List<FoundEdition> editions) {
        List<FoundSeries> series = editions.stream()
                .map(FoundEdition::series)
                .filter(Objects::nonNull)
                .toList();
        if (series.isEmpty()) {
            return null;
        }
        FoundSeries chosen = series.getFirst();
        Integer part = series.stream()
                .filter(other -> keyOf(other.name()).equals(keyOf(chosen.name())))
                .map(FoundSeries::part)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
        FoundSeries merged = new FoundSeries(chosen.name(), part);
        return knownSeriesNamesService.named(merged);
    }

    private String shortened(String description) {
        String text = description.strip().replaceAll("\\s+", " ");
        if (text.length() <= MAX_DESCRIPTION) {
            return text;
        }
        String cut = text.substring(0, MAX_DESCRIPTION - ELLIPSIS.length());
        int sentenceEnd = cut.lastIndexOf(". ");
        if (sentenceEnd > MAX_DESCRIPTION / 2) {
            return cut.substring(0, sentenceEnd + 1);
        }
        int wordEnd = cut.lastIndexOf(' ');
        return cut.substring(0, wordEnd > 0 ? wordEnd : cut.length()) + ELLIPSIS;
    }
}
