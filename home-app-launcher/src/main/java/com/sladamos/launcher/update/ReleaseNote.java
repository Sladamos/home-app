package com.sladamos.launcher.update;

import java.util.Locale;

public record ReleaseNote(String pl, String en) {

    private static final String POLISH = "pl";

    public String in(Locale locale) {
        return POLISH.equals(locale.getLanguage()) ? pl : en;
    }
}
