package com.sladamos.book.domain.cover;

import java.util.Optional;

public interface CoverStorage {

    CoverId store(byte[] image);

    CoverId copy(CoverId source);

    Optional<byte[]> load(CoverId id, CoverVariant variant);

    void remove(CoverId id);
}
