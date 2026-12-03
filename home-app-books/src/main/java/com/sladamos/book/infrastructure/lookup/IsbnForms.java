package com.sladamos.book.infrastructure.lookup;

import com.sladamos.book.domain.details.Isbn;
import com.sladamos.book.domain.exception.InvalidValueException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class IsbnForms {

    private static final Pattern WRITTEN_ISBN = Pattern.compile("[0-9][0-9-]{8,15}[0-9Xx]");

    private static final String BOOKLAND = "978";

    private static final int ISBN_10 = 10;

    private static final int ISBN_13 = 13;

    private static final int MAX_GROUP = 5;

    private static final int MAX_PUBLISHER = 7;

    public Optional<Isbn> isbnIn(String text) {
        Matcher written = WRITTEN_ISBN.matcher(text);
        while (written.find()) {
            Optional<Isbn> isbn = validIsbn(written.group());
            if (isbn.isPresent()) {
                return isbn;
            }
        }
        return Optional.empty();
    }

    public List<String> hyphenatedForms(Isbn isbn) {
        List<String> forms = new ArrayList<>();
        Optional<String> isbn13 = isbn13Of(isbn.digits());
        Optional<String> isbn10 = isbn10Of(isbn.digits());
        isbn13.ifPresent(digits -> forms.addAll(hyphenated(digits.substring(0, 3) + "-", digits.substring(3))));
        isbn10.ifPresent(digits -> forms.addAll(hyphenated("", digits)));
        return forms;
    }

    private Optional<Isbn> validIsbn(String written) {
        try {
            return Optional.of(new Isbn(written));
        } catch (InvalidValueException exception) {
            return Optional.empty();
        }
    }

    private List<String> hyphenated(String prefix, String digits) {
        List<String> forms = new ArrayList<>();
        String body = digits.substring(0, digits.length() - 1);
        String check = digits.substring(digits.length() - 1);
        for (int group = 1; group <= MAX_GROUP; group++) {
            for (int publisher = 1; publisher <= MAX_PUBLISHER; publisher++) {
                if (group + publisher < body.length()) {
                    forms.add(prefix
                            + body.substring(0, group) + "-"
                            + body.substring(group, group + publisher) + "-"
                            + body.substring(group + publisher) + "-"
                            + check);
                }
            }
        }
        return forms;
    }

    private Optional<String> isbn13Of(String digits) {
        if (digits.length() == ISBN_13) {
            return Optional.of(digits);
        }
        String body = BOOKLAND + digits.substring(0, ISBN_10 - 1);
        int sum = 0;
        for (int index = 0; index < body.length(); index++) {
            sum += Character.getNumericValue(body.charAt(index)) * (index % 2 == 0 ? 1 : 3);
        }
        return Optional.of(body + (10 - sum % 10) % 10);
    }

    private Optional<String> isbn10Of(String digits) {
        if (digits.length() == ISBN_10) {
            return Optional.of(digits);
        }
        if (!digits.startsWith(BOOKLAND)) {
            return Optional.empty();
        }
        String body = digits.substring(3, ISBN_13 - 1);
        int sum = 0;
        for (int index = 0; index < body.length(); index++) {
            sum += Character.getNumericValue(body.charAt(index)) * (ISBN_10 - index);
        }
        int check = (11 - sum % 11) % 11;
        return Optional.of(body + (check == 10 ? "X" : String.valueOf(check)));
    }
}
