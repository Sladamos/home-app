package com.sladamos.book.infrastructure.lookup;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class TitleVolumes {

    private static final Pattern VOLUME_IN_BRACKETS = Pattern.compile("^(.+?)\\s*\\(([^()]+)\\)\\s*$");

    private static final Pattern VOLUME_AFTER_TITLE = Pattern.compile(
            "^(.+?)[\\s,.:;-]+((?:t|tom|cz|część|vol|volume|ks|księga|part)\\.?\\s*(?:[0-9]{1,3}|[ivxl]{1,6}))\\.?\\s*$",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    private final VolumeNumbers volumeNumbers;

    public TitleVolumes(VolumeNumbers volumeNumbers) {
        this.volumeNumbers = volumeNumbers;
    }

    public TitleWithVolume split(String fullTitle) {
        return splitAt(VOLUME_IN_BRACKETS, fullTitle)
                .or(() -> splitAt(VOLUME_AFTER_TITLE, fullTitle))
                .orElseGet(() -> new TitleWithVolume(fullTitle, null));
    }

    private Optional<TitleWithVolume> splitAt(Pattern pattern, String fullTitle) {
        Matcher matcher = pattern.matcher(fullTitle);
        if (!matcher.matches()) {
            return Optional.empty();
        }
        String title = matcher.group(1).strip();
        Optional<Integer> volume = volumeNumbers.volumeOf(matcher.group(2));
        return volume.map(number -> new TitleWithVolume(title, number));
    }
}
