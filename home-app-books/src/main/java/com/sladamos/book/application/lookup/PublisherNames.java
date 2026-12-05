package com.sladamos.book.application.lookup;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PublisherNames {

    private static final Pattern PUBLISHING_HOUSE_PREFIX =
            Pattern.compile("^(?:Wydawnictwo|Wyd\\.)\\s+(.+)$", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    private static final String QUOTES = "^[\"„”“']+|[\"„”“']+$";

    public String shortened(String publisher) {
        Matcher matcher = PUBLISHING_HOUSE_PREFIX.matcher(publisher.strip());
        if (!matcher.matches()) {
            return publisher.strip();
        }
        return matcher.group(1).replaceAll(QUOTES, "").strip();
    }
}
