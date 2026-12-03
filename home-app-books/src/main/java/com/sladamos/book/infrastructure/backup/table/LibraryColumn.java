package com.sladamos.book.infrastructure.backup.table;

import java.util.List;

public enum LibraryColumn {
    ID("ID", "ID", List.of("id")),
    NUMBER("Lp.", "No.", List.of("lp", "no", "nr")),
    TITLE("Tytuł", "Title", List.of("tytul", "title")),
    AUTHORS("Autorzy", "Authors", List.of("autor", "autorzy", "author", "authors")),
    GENRES("Gatunki", "Genres", List.of("gatunek", "gatunki", "genre", "genres")),
    SERIES("Seria", "Series", List.of("seria", "seriatom", "cykl", "series")),
    SERIES_PLACE("Miejsce w serii", "Place in series", List.of("miejscewserii", "placeinseries")),
    SERIES_PART("Część", "Part", List.of("czesc", "nrczesci", "part")),
    VOLUME("Tom", "Volume", List.of("tom", "volume")),
    VOLUMES("Tomów", "Volumes", List.of("tomow", "liczbatomow", "volumes")),
    PUBLISHER("Wydawnictwo", "Publisher", List.of("wydawnictwo", "wydawca", "publisher")),
    PUBLISHED(
            "Data wydania",
            "Published",
            List.of(
                    "datawydania",
                    "rokwydania",
                    "rok",
                    "data",
                    "published",
                    "year",
                    "publicationdate",
                    "publicationyear")),
    PAGES("Strony", "Pages", List.of("strony", "str", "stron", "liczbastron", "pages", "pagecount")),
    BINDING("Oprawa", "Binding", List.of("oprawa", "okladka", "binding")),
    LANGUAGE("Język", "Language", List.of("jezyk", "language")),
    ISBN("ISBN", "ISBN", List.of("isbn")),
    COLOR("Kolor", "Colour", List.of("kolor", "kolory", "kolorokladki", "colour", "color")),
    FILM_COVER("Okładka filmowa", "Film cover", List.of("okladkafilmowa", "filmcover")),
    RATING("Ocena", "Rating", List.of("ocena", "gwiazdki", "rating")),
    FAVORITE("Ulubiona", "Favourite", List.of("ulubiona", "ulubione", "favourite", "favorite")),
    COPY("Egzemplarz", "Copy", List.of("egzemplarz", "stan", "copy")),
    PERSON("Osoba", "Person", List.of("osoba", "person")),
    SINCE("Od kiedy", "Since", List.of("odkiedy", "since")),
    READING("Czytanie", "Reading", List.of("czytanie", "statusczytania", "reading")),
    READ_ON("Przeczytana", "Read on", List.of("przeczytana", "dataprzeczytania", "readon")),
    DESCRIPTION("Opis", "Description", List.of("opis", "description"));

    private final String polishHeader;

    private final String englishHeader;

    private final List<String> headerKeys;

    LibraryColumn(String polishHeader, String englishHeader, List<String> headerKeys) {
        this.polishHeader = polishHeader;
        this.englishHeader = englishHeader;
        this.headerKeys = headerKeys;
    }

    public String polishHeader() {
        return polishHeader;
    }

    public String englishHeader() {
        return englishHeader;
    }

    public List<String> headerKeys() {
        return headerKeys;
    }
}
