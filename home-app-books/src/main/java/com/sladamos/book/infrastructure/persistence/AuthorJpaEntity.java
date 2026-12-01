package com.sladamos.book.infrastructure.persistence;

import com.sladamos.book.domain.details.AuthorName;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "author")
public class AuthorJpaEntity {

    @Id
    private UUID id;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "name_key", nullable = false)
    private String nameKey;

    protected AuthorJpaEntity() {}

    public AuthorJpaEntity(AuthorName name) {
        this.id = UUID.randomUUID();
        this.name = name.value();
        this.nameKey = name.key();
    }

    public String getName() {
        return name;
    }

    public String getNameKey() {
        return nameKey;
    }
}
