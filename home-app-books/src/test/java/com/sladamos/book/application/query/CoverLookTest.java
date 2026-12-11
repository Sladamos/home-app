package com.sladamos.book.application.query;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.book.domain.details.Authorship;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CoverLookTest {

    private static final UUID COVER_ID = UUID.randomUUID();

    @Test
    void shouldLookLikeTheBookWithItsVolume() {
        EditionView edition = new EditionView(null, null, null, null, null, null, null, false, 2, 3);

        assertThat(new CoverLook(book(List.of("J. R. R. Tolkien", "Ktoś"), edition)))
                .isEqualTo(new CoverLook("J. R. R. Tolkien", "#1d2f6b", COVER_ID, 2));
    }

    @Test
    void shouldLookLikeABookWithoutAnAuthorAndAnEdition() {
        assertThat(new CoverLook(book(List.of(), null))).isEqualTo(new CoverLook(null, "#1d2f6b", COVER_ID, null));
    }

    private BookSummary book(List<String> authors, EditionView edition) {
        AuthorsView authorsView = new AuthorsView(Authorship.NAMED, authors);
        DetailsView details = new DetailsView(List.of(), null, null, false, "#1d2f6b", edition, null);
        return new BookSummary(UUID.randomUUID(), "Dwie Wieże", authorsView, details, null, null, COVER_ID, null);
    }
}
