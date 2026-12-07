package com.sladamos.launcher.update;

import java.util.List;
import java.util.stream.Collectors;

public class ReleaseNotesList {

    private final int shownNotes;

    public ReleaseNotesList(int shownNotes) {
        this.shownNotes = shownNotes;
    }

    public String htmlOf(List<String> notes) {
        if (notes.isEmpty()) {
            return "";
        }
        String rows = notes.stream().limit(shownNotes).map(this::rowOf).collect(Collectors.joining());
        return "<table cellpadding='0' cellspacing='0'>" + rows + "</table>";
    }

    public int hiddenOf(List<String> notes) {
        return Math.max(0, notes.size() - shownNotes);
    }

    private String rowOf(String note) {
        String text = note.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        return "<tr><td valign='top' style='padding-right:6px;padding-bottom:6px'>•</td>"
                + "<td valign='top' style='padding-bottom:6px'>" + text + "</td></tr>";
    }
}
