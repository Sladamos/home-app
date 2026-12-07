package com.sladamos.launcher.module;

import java.util.Locale;

public record ModuleNames(String pl, String en) {

    private static final String POLISH = "pl";

    public String in(Locale locale) {
        return POLISH.equals(locale.getLanguage()) ? pl : en;
    }
}
