package com.sladamos.architecture.samples.naming;

import com.sladamos.architecture.samples.layers.infrastructure.BookEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookRepository extends JpaRepository<BookEntity, UUID> {}
