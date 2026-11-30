package com.sladamos.book.domain.cover;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class InMemoryCoverStorage implements CoverStorage {

    private final Map<CoverId, byte[]> images = new HashMap<>();

    @Override
    public CoverId store(byte[] image) {
        CoverId id = new CoverId(UUID.randomUUID());
        images.put(id, image.clone());
        return id;
    }

    @Override
    public CoverId copy(CoverId source) {
        return store(images.get(source));
    }

    @Override
    public Optional<byte[]> load(CoverId id, CoverVariant variant) {
        return Optional.ofNullable(images.get(id)).map(byte[]::clone);
    }

    @Override
    public void remove(CoverId id) {
        images.remove(id);
    }

    public int size() {
        return images.size();
    }
}
