package com.sladamos.book.domain.details;

public record Edition(
        Isbn isbn,
        Publisher publisher,
        PublicationDate publication,
        Binding binding,
        Language language,
        PageCount pageCount,
        boolean filmCover,
        Volume volume) {

    public static final Edition UNKNOWN = new Edition(null, null, null, null, null, null, false, null);
}
