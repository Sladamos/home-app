package com.sladamos.book.infrastructure.lookup;

import com.sladamos.book.application.lookup.FoundEditionBuilder;

public record TitleWithVolume(String title, Integer volume) {

    public void describe(FoundEditionBuilder builder) {
        builder.title(title);
        if (volume != null) {
            builder.volume(volume);
        }
    }
}
