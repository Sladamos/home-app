package com.sladamos.launcher;

public record StartFailureTexts(String title, String body) {

    public StartFailureTexts(String title) {
        this(title, "");
    }

    public boolean hasBody() {
        return !body.isBlank();
    }
}
