package com.sladamos.architecture.samples.layers.infrastructure;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShelfRepository extends JpaRepository<BookEntity, UUID> {}
