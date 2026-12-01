package com.sladamos.book.legacy.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.sladamos.book.domain.details.NameKey;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "GENRE")
public class GenreEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @NotBlank(message = "genre.validation.name")
    @Column(unique = true)
    private String name;

    @Column(name = "name_key", nullable = false)
    private String nameKey;

    public GenreEntity() {}

    @PrePersist
    @PreUpdate
    private void computeNameKey() {
        nameKey = new NameKey(name).value();
    }

    @JsonCreator
    public GenreEntity(String name) {
        this.name = name;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof GenreEntity that && Objects.equals(id, that.id) && Objects.equals(name, that.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, name);
    }

    @Override
    public String toString() {
        return "GenreEntity[id=" + id + ", name=" + name + "]";
    }
}
