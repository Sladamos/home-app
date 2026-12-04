package com.sladamos.book.infrastructure.backup.table;

import com.sladamos.book.application.backup.TableLanguage;
import com.sladamos.book.application.text.WordKeys;
import com.sladamos.book.domain.copy.CopyStatus;
import com.sladamos.book.domain.details.Authorship;
import com.sladamos.book.domain.details.Binding;
import com.sladamos.book.domain.details.PaletteColor;
import com.sladamos.book.domain.reading.ReadingStatus;
import com.sladamos.book.domain.series.SeriesSlot;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class TableWords {

    private static final Set<String> YES_KEYS = Set.of("tak", "t", "yes", "y", "x", "1", "true");

    private static final int NOUN_FORM_LENGTH = 5;

    private static final Locale POLISH = Locale.forLanguageTag("pl");

    private final WordKeys wordKeys;

    private final WordList<Binding> bindings;

    private final WordList<SeriesSlot> seriesSlots;

    private final WordList<CopyStatus> copyStatuses;

    private final WordList<ReadingStatus> readingStatuses;

    private final WordList<Authorship> authorships;

    private final WordList<PaletteColor> paletteColors;

    public TableWords(WordKeys wordKeys) {
        this.wordKeys = wordKeys;
        this.bindings = new WordList<>(
                Map.of(
                        Binding.PAPERBACK, List.of("Miękka", "Paperback", "Broszura", "Soft"),
                        Binding.HARDCOVER, List.of("Twarda", "Hardcover", "Hardback", "Hard")),
                wordKeys);
        this.seriesSlots = new WordList<>(
                Map.of(
                        SeriesSlot.PART, List.of("Część", "Part"),
                        SeriesSlot.EXTRA_BEFORE_FIRST, List.of("Dodatek przed 1. częścią", "Extra before part 1"),
                        SeriesSlot.EXTRA_AFTER_PART, List.of("Dodatek po części", "Extra after the part"),
                        SeriesSlot.EXTRA_AT_END, List.of("Dodatek na końcu", "Extra at the end"),
                        SeriesSlot.UNNUMBERED, List.of("Bez numeru", "Unnumbered")),
                wordKeys);
        this.copyStatuses = new WordList<>(
                Map.of(
                        CopyStatus.ON_SHELF, List.of("Na półce", "On the shelf"),
                        CopyStatus.LENT_TO, List.of("Pożyczona komuś", "Lent out", "Pożyczone komuś"),
                        CopyStatus.BORROWED_FROM, List.of("Pożyczona od kogoś", "Borrowed", "Pożyczone od kogoś"),
                        CopyStatus.RETURNED_TO_OWNER, List.of("Oddana", "Returned", "Oddane"),
                        CopyStatus.WISHLIST, List.of("Lista życzeń", "Wishlist")),
                wordKeys);
        this.readingStatuses = new WordList<>(
                Map.of(
                        ReadingStatus.NOT_READ, List.of("Nieprzeczytana", "Not read"),
                        ReadingStatus.READING, List.of("W trakcie czytania", "Reading now", "Czytam", "Reading"),
                        ReadingStatus.FINISHED, List.of("Przeczytana", "Finished", "Read")),
                wordKeys);
        this.authorships = new WordList<>(
                Map.of(
                        Authorship.UNKNOWN, List.of("Autor nieznany", "Unknown author", "Nieznany", "Unknown"),
                        Authorship.COLLECTIVE, List.of("Praca zbiorowa", "Collective work")),
                wordKeys);
        this.paletteColors = new WordList<>(paletteNames(), wordKeys);
    }

    public String headerOf(LibraryColumn column, TableLanguage language) {
        return language == TableLanguage.PL ? column.polishHeader() : column.englishHeader();
    }

    public Optional<LibraryColumn> columnOf(String header) {
        String key = wordKeys.keyOf(header);
        return Arrays.stream(LibraryColumn.values())
                .filter(column -> column.headerKeys().contains(key))
                .findFirst();
    }

    public WordList<Binding> bindings() {
        return bindings;
    }

    public WordList<SeriesSlot> seriesSlots() {
        return seriesSlots;
    }

    public WordList<CopyStatus> copyStatuses() {
        return copyStatuses;
    }

    public WordList<ReadingStatus> readingStatuses() {
        return readingStatuses;
    }

    public WordList<Authorship> authorships() {
        return authorships;
    }

    public WordList<PaletteColor> paletteColors() {
        return paletteColors;
    }

    public String yesNo(boolean yes, TableLanguage language) {
        if (language == TableLanguage.PL) {
            return yes ? "Tak" : "Nie";
        }
        return yes ? "Yes" : "No";
    }

    public boolean isYes(String word) {
        return YES_KEYS.contains(wordKeys.keyOf(word));
    }

    public String languageName(String code, TableLanguage language) {
        Locale locale = language == TableLanguage.PL ? POLISH : Locale.ENGLISH;
        String name = Locale.forLanguageTag(code).getDisplayLanguage(locale);
        return name.isEmpty() ? code : name.substring(0, 1).toUpperCase(locale) + name.substring(1);
    }

    public Optional<String> languageCodeOf(String word) {
        String key = wordKeys.keyOf(word);
        return Arrays.stream(Locale.getISOLanguages())
                .filter(code -> code.equals(key) || isNameOf(code, key))
                .findFirst();
    }

    private boolean isNameOf(String code, String key) {
        Locale language = Locale.forLanguageTag(code);
        String polish = wordKeys.keyOf(language.getDisplayLanguage(POLISH));
        String english = wordKeys.keyOf(language.getDisplayLanguage(Locale.ENGLISH));
        boolean nounForm = key.length() >= NOUN_FORM_LENGTH
                && key.endsWith("a")
                && polish.startsWith(key.substring(0, key.length() - 1));
        return key.equals(polish) || key.equals(english) || nounForm;
    }

    private Map<PaletteColor, List<String>> paletteNames() {
        return Map.ofEntries(
                Map.entry(PaletteColor.BLACK, List.of("Czarny", "Black")),
                Map.entry(PaletteColor.GRAY, List.of("Szary", "Grey", "Gray")),
                Map.entry(PaletteColor.SILVER, List.of("Srebrny", "Silver")),
                Map.entry(PaletteColor.WHITE, List.of("Biały", "White")),
                Map.entry(PaletteColor.BEIGE, List.of("Beżowy", "Beige", "Kremowy")),
                Map.entry(PaletteColor.BROWN, List.of("Brązowy", "Brown")),
                Map.entry(PaletteColor.GOLD, List.of("Złoty", "Gold")),
                Map.entry(PaletteColor.YELLOW, List.of("Żółty", "Yellow")),
                Map.entry(PaletteColor.ORANGE, List.of("Pomarańczowy", "Orange", "Pomarań")),
                Map.entry(PaletteColor.RED, List.of("Czerwony", "Red")),
                Map.entry(PaletteColor.PINK, List.of("Różowy", "Pink")),
                Map.entry(PaletteColor.FUCHSIA, List.of("Fuksja", "Fuchsia", "Fuksjowy")),
                Map.entry(PaletteColor.PURPLE, List.of("Fioletowy", "Purple", "Fiolet")),
                Map.entry(PaletteColor.DARK_BLUE, List.of("Ciemny niebieski", "Dark blue", "Granatowy", "Navy")),
                Map.entry(PaletteColor.BLUE, List.of("Niebieski", "Blue")),
                Map.entry(PaletteColor.TURQUOISE, List.of("Turkusowy", "Turquoise", "Turkus", "Morski")),
                Map.entry(PaletteColor.DARK_GREEN, List.of("Ciemny zielony", "Dark green")),
                Map.entry(PaletteColor.GREEN, List.of("Zielony", "Green")),
                Map.entry(PaletteColor.LIGHT_GREEN, List.of("Jasny zielony", "Light green")),
                Map.entry(PaletteColor.MULTICOLOR, List.of("Kolorowa", "Multicoloured", "Kolorowy", "Multicolor")));
    }
}
