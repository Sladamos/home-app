package com.sladamos.book.domain.series;

import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.exception.InvalidValueException;
import java.util.LinkedHashSet;
import java.util.Set;

public final class Series {

    private final SeriesId id;
    private SeriesName name;
    private Set<Genre> mainGenres = Set.of();

    public Series(SeriesId id, SeriesName name, Set<Genre> mainGenres) {
        if (id == null) {
            throw new InvalidValueException("book.validation.seriesId");
        }
        this.id = id;
        rename(name);
        changeMainGenres(mainGenres);
    }

    public void rename(SeriesName newName) {
        if (newName == null) {
            throw new InvalidValueException("book.validation.seriesName");
        }
        this.name = newName;
    }

    public void changeMainGenres(Set<Genre> newGenres) {
        this.mainGenres = newGenres == null ? Set.of() : new LinkedHashSet<>(newGenres);
    }

    public SeriesId id() {
        return id;
    }

    public SeriesName name() {
        return name;
    }

    public Set<Genre> mainGenres() {
        return Set.copyOf(mainGenres);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Series that && id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "Series[id=" + id.value() + ", name=" + name.value() + "]";
    }
}
