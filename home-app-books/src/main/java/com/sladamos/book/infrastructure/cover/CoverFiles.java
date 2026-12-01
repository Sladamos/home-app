package com.sladamos.book.infrastructure.cover;

import java.util.Optional;

public interface CoverFiles {

    void write(String name, byte[] content);

    Optional<byte[]> read(String name);

    void delete(String name);
}
