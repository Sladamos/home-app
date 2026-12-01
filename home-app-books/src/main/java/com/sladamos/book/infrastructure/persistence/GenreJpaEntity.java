package com.sladamos.book.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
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

    protected GenreJpaEntity() {}

    public GenreJpaEntity(UUID id, String name, String nameKey) {
        this.id = id;
        this.name = name;
        this.nameKey = nameKey;
    }

    public String getName() {
        return name;
    }

    public String getNameKey() {
        return nameKey;
    }
}
