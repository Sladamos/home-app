package com.sladamos.book.infrastructure.cover;

import com.sladamos.book.domain.cover.CoverId;
import com.sladamos.book.domain.cover.CoverStorage;
import com.sladamos.book.domain.cover.CoverVariant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class ScaledCoverStorage implements CoverStorage {

    public static final String THUMBNAILS_FOLDER = "thumbnails";

    public static final String FULL_COVERS_FOLDER = "covers";

    private final CoverImageProcessor coverImageProcessor;

    private final CoverFiles coverFiles;

    public ScaledCoverStorage(CoverImageProcessor coverImageProcessor, CoverFiles coverFiles) {
        this.coverImageProcessor = coverImageProcessor;
        this.coverFiles = coverFiles;
    }

    @Override
    public CoverId store(byte[] image) {
        Map<CoverVariant, byte[]> variants = coverImageProcessor.scale(image);
        CoverId id = new CoverId(UUID.randomUUID());
        variants.forEach((variant, content) -> coverFiles.write(nameOf(id, variant), content));
        return id;
    }

    @Override
    public CoverId copy(CoverId source) {
        CoverId id = new CoverId(UUID.randomUUID());
        for (CoverVariant variant : CoverVariant.values()) {
            Optional<byte[]> content = coverFiles.read(nameOf(source, variant));
            content.ifPresent(bytes -> coverFiles.write(nameOf(id, variant), bytes));
        }
        return id;
    }

    @Override
    public Optional<byte[]> load(CoverId id, CoverVariant variant) {
        return coverFiles.read(nameOf(id, variant));
    }

    @Override
    public void remove(CoverId id) {
        for (CoverVariant variant : CoverVariant.values()) {
            coverFiles.delete(nameOf(id, variant));
        }
    }

    private String nameOf(CoverId id, CoverVariant variant) {
        String folder =
                switch (variant) {
                    case THUMBNAIL -> THUMBNAILS_FOLDER;
                    case FULL -> FULL_COVERS_FOLDER;
                };
        return folder + "/" + id.value() + ".jpg";
    }
}
