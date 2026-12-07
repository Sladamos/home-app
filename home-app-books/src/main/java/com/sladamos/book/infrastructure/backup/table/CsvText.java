package com.sladamos.book.infrastructure.backup.table;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class CsvText {

    private static final char BYTE_ORDER_MARK = '\uFEFF';

    private static final char QUOTE = '"';

    private static final char WRITTEN_SEPARATOR = ';';

    private static final List<Character> SEPARATORS = List.of(';', ',', '\t');

    private static final Charset WINDOWS_POLISH = Charset.forName("windows-1250");

    public String decoded(byte[] file) {
        try {
            String text = StandardCharsets.UTF_8
                    .newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(file))
                    .toString();
            return text.isEmpty() || text.charAt(0) != BYTE_ORDER_MARK ? text : text.substring(1);
        } catch (CharacterCodingException exception) {
            return new String(file, WINDOWS_POLISH);
        }
    }

    public List<List<String>> rowsOf(String text) {
        char separator = separatorOf(text);
        List<List<String>> rows = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean quoted = false;
        for (int index = 0; index < text.length(); index++) {
            char current = text.charAt(index);
            if (quoted) {
                boolean escapedQuote = current == QUOTE && index + 1 < text.length() && text.charAt(index + 1) == QUOTE;
                if (escapedQuote) {
                    cell.append(QUOTE);
                    index++;
                } else if (current == QUOTE) {
                    quoted = false;
                } else {
                    cell.append(current);
                }
            } else if (current == QUOTE) {
                quoted = true;
            } else if (current == separator) {
                row.add(cell.toString());
                cell.setLength(0);
            } else if (current == '\n') {
                row.add(cell.toString());
                cell.setLength(0);
                rows.add(row);
                row = new ArrayList<>();
            } else if (current != '\r') {
                cell.append(current);
            }
        }
        if (!cell.isEmpty() || !row.isEmpty()) {
            row.add(cell.toString());
            rows.add(row);
        }
        return rows;
    }

    public String textOf(List<List<String>> rows) {
        String lines = rows.stream()
                .map(row ->
                        row.stream().map(this::quoted).collect(Collectors.joining(String.valueOf(WRITTEN_SEPARATOR))))
                .collect(Collectors.joining("\r\n", "", "\r\n"));
        return BYTE_ORDER_MARK + lines;
    }

    private String quoted(String cell) {
        boolean needsQuotes = SEPARATORS.stream().anyMatch(separator -> cell.indexOf(separator) >= 0)
                || cell.indexOf(QUOTE) >= 0
                || cell.indexOf('\n') >= 0
                || cell.indexOf('\r') >= 0;
        return needsQuotes ? QUOTE + cell.replace("\"", "\"\"") + QUOTE : cell;
    }

    private char separatorOf(String text) {
        int lineEnd = text.indexOf('\n');
        String firstLines = text.substring(0, lineEnd < 0 ? text.length() : Math.min(text.length(), lineEnd * 5 + 1));
        String outsideQuotes = outsideQuotes(firstLines);
        return SEPARATORS.stream()
                .max(Comparator.comparingLong(separator -> outsideQuotes
                        .chars()
                        .filter(character -> character == separator)
                        .count()))
                .orElse(WRITTEN_SEPARATOR);
    }

    private String outsideQuotes(String text) {
        StringBuilder outside = new StringBuilder();
        boolean quoted = false;
        for (int index = 0; index < text.length(); index++) {
            char current = text.charAt(index);
            if (current == QUOTE) {
                quoted = !quoted;
            } else if (!quoted) {
                outside.append(current);
            }
        }
        return outside.toString();
    }
}
