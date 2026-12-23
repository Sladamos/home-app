package com.sladamos.architecture.samples.layers.infrastructure;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.util.UUID;

@Entity
public class BookEntity {

    @Id
    private UUID id;

    public UUID id() {
        return id;
    }
}
