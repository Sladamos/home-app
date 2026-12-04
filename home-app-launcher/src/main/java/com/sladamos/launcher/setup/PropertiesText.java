package com.sladamos.launcher.setup;

import java.util.HexFormat;

public class PropertiesText {

    private static final char FIRST_PLAIN = ' ';
    private static final char LAST_PLAIN = '~';
    private static final char BACKSLASH = '\\';
    private static final String ESCAPED_BACKSLASH = "\\\\";
    private static final String ESCAPED_LEADING_SPACE = "\\ ";
    private static final String UNICODE_ESCAPE = "\\u";

    public String lineOf(String key, String value) {
        return key + "=" + escaped(value) + "\n";
    }

    private String escaped(String value) {
        StringBuilder escaped = new StringBuilder();
        for (int index = 0; index < value.length(); index++) {
            char character = value.charAt(index);
            escaped.append(escapedCharacter(character, index));
        }
        return escaped.toString();
    }

    private String escapedCharacter(char character, int index) {
        if (character == BACKSLASH) {
            return ESCAPED_BACKSLASH;
        }
        if (character == ' ' && index == 0) {
            return ESCAPED_LEADING_SPACE;
        }
        if (character < FIRST_PLAIN || character > LAST_PLAIN) {
            return UNICODE_ESCAPE + HexFormat.of().toHexDigits(character);
        }
        return String.valueOf(character);
    }
}
