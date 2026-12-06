package com.sladamos.book.infrastructure.persistence;

import com.sladamos.book.domain.details.Genre;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "genre")
public class GenreJpaEntity {

    @Id
    private UUID id;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "name_key", nullable = false)
    private String nameKey;

    @Column(name = "reading_factor", precision = 2, scale = 1)
    private BigDecimal readingFactor;

    protected GenreJpaEntity() {}

    public GenreJpaEntity(Genre name) {
        this.id = UUID.randomUUID();
        this.name = name.value();
        this.nameKey = name.key();
    }

    public UUID getId() {
        return id;
    }

    public void rename(Genre name) {
        this.name = name.value();
        this.nameKey = name.key();
    }

    public String getName() {
        return name;
    }

    public String getNameKey() {
        return nameKey;
    }

    public BigDecimal getReadingFactor() {
        return readingFactor;
    }

    public void setReadingFactor(BigDecimal readingFactor) {
        this.readingFactor = readingFactor;
    }
}
