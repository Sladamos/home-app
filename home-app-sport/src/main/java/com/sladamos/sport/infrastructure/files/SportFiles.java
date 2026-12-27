package com.sladamos.sport.infrastructure.files;

import java.util.Optional;

public interface SportFiles {

    void write(String name, byte[] content);

    Optional<byte[]> read(String name);

    void delete(String name);
}
