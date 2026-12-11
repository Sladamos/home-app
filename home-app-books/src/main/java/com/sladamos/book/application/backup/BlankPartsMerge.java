package com.sladamos.book.application.backup;

import com.sladamos.book.domain.BookSnapshot;
import com.sladamos.book.domain.details.BookDetails;
import com.sladamos.book.domain.details.Edition;
import java.util.EnumSet;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class BlankPartsMerge {

    public BookSnapshot merged(BookVersions versions, Set<BookPart> blankParts) {
        if (blankParts.isEmpty()) {
            return versions.loaded();
        }
        Set<BookPart> keptParts = keptParts(versions, blankParts);
        PartSources sources = new PartSources(versions, keptParts);
        BookSnapshot loaded = versions.loaded();
        return new BookSnapshot(
                loaded.id(),
                sources.of(BookPart.TITLE).title(),
                sources.of(BookPart.AUTHORS).authors(),
                detailsFrom(sources),
                loaded.cover(),
                sources.of(BookPart.COPY).copy(),
                sources.of(BookPart.READING).reading(),
                loaded.trashedAt());
    }

    private Set<BookPart> keptParts(BookVersions versions, Set<BookPart> blankParts) {
        Set<BookPart> kept = EnumSet.copyOf(blankParts);
        if (blankParts.contains(BookPart.PLACE_IN_SERIES) && versions.agreeOn(BookPart.SERIES)) {
            kept.add(BookPart.SERIES);
        }
        if (blankParts.contains(BookPart.COPY_SINCE) && versions.agreeOn(BookPart.COPY)) {
            kept.add(BookPart.COPY);
        }
        if (blankParts.contains(BookPart.READ_ON) && versions.agreeOn(BookPart.READING)) {
            kept.add(BookPart.READING);
        }
        return kept;
    }

    private BookDetails detailsFrom(PartSources sources) {
        return new BookDetails(
                sources.of(BookPart.GENRES).details().genres(),
                sources.of(BookPart.DESCRIPTION).details().description(),
                sources.of(BookPart.RATING).details().rating(),
                sources.of(BookPart.FAVORITE).details().favorite(),
                sources.of(BookPart.COVER_COLOR).details().coverColor(),
                editionFrom(sources),
                sources.of(BookPart.SERIES).details().series());
    }

    private Edition editionFrom(PartSources sources) {
        return new Edition(
                sources.editionOf(BookPart.ISBN).isbn(),
                sources.editionOf(BookPart.PUBLISHER).publisher(),
                sources.editionOf(BookPart.PUBLICATION_DATE).publication(),
                sources.editionOf(BookPart.BINDING).binding(),
                sources.editionOf(BookPart.LANGUAGE).language(),
                sources.editionOf(BookPart.PAGE_COUNT).pageCount(),
                sources.editionOf(BookPart.FILM_COVER).filmCover(),
                sources.editionOf(BookPart.VOLUME).volume());
    }

    private record PartSources(BookVersions versions, Set<BookPart> keptParts) {

        private BookSnapshot of(BookPart part) {
            return keptParts.contains(part) ? versions.current() : versions.loaded();
        }

        private Edition editionOf(BookPart part) {
            return of(part).details().edition();
        }
    }
}
