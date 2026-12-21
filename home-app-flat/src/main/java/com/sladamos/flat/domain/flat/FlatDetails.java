package com.sladamos.flat.domain.flat;

public record FlatDetails(FlatName name, FlatLink link, FlatContact contact, FlatNotes notes) {

    public FlatDetails withNotes(FlatNotes newNotes) {
        return new FlatDetails(name, link, contact, newNotes);
    }
}
