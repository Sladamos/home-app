package com.sladamos.architecture.samples.naming.infrastructure;

import com.sladamos.architecture.samples.layers.infrastructure.BookEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface Books extends JpaRepository<BookEntity, UUID> {}
