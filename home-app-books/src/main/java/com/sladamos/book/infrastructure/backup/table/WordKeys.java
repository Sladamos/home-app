package com.sladamos.book.infrastructure.backup.table;

import java.text.Normalizer;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class WordKeys {

    public String keyOf(String text) {
        String decomposed = Normalizer.normalize(text, Normalizer.Form.NFKD)
                .replace('ł', 'l')
                .replace('Ł', 'L');
        return decomposed.replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }
}
