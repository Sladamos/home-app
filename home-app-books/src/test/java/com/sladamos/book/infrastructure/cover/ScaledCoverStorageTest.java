package com.sladamos.book.infrastructure.cover;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.book.domain.cover.CoverId;
import com.sladamos.book.domain.cover.CoverVariant;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.util.UUID;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ScaledCoverStorageTest {

    @TempDir
    private Path temporaryDirectory;

    private ScaledCoverStorage storageIn(Path directory) {
        LocalCoverFiles localCoverFiles = new LocalCoverFiles(directory);
        return new ScaledCoverStorage(new CoverImageProcessor(), localCoverFiles);
    }

    private byte[] png(int width, int height) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB), "png", output);
        return output.toByteArray();
    }

    private int widthOf(byte[] image) throws IOException {
        return ImageIO.read(new ByteArrayInputStream(image)).getWidth();
    }

    @Test
    void shouldStoreThumbnailAndFullCoverInNewDirectory() throws IOException {
        Path coverDirectory = temporaryDirectory.resolve("covers");
        ScaledCoverStorage scaledCoverStorage = storageIn(coverDirectory);

        CoverId id = scaledCoverStorage.store(png(1000, 1500));

        assertThat(widthOf(scaledCoverStorage.load(id, CoverVariant.THUMBNAIL).orElseThrow()))
                .isEqualTo(200);
        assertThat(widthOf(scaledCoverStorage.load(id, CoverVariant.FULL).orElseThrow()))
                .isEqualTo(800);
        assertThat(coverDirectory.resolve("thumbnails").resolve(id.value() + ".jpg"))
                .exists();
        assertThat(coverDirectory.resolve("covers").resolve(id.value() + ".jpg"))
                .exists();
    }

    @Test
    void shouldCopyCoverUnderNewId() throws IOException {
        ScaledCoverStorage scaledCoverStorage = storageIn(temporaryDirectory);
        CoverId source = scaledCoverStorage.store(png(300, 450));

        CoverId copy = scaledCoverStorage.copy(source);
        scaledCoverStorage.remove(source);

        assertThat(copy).isNotEqualTo(source);
        assertThat(scaledCoverStorage.load(copy, CoverVariant.THUMBNAIL)).isPresent();
        assertThat(scaledCoverStorage.load(copy, CoverVariant.FULL)).isPresent();
    }

    @Test
    void shouldRemoveBothVariantsAndIgnoreMissingCover() throws IOException {
        ScaledCoverStorage scaledCoverStorage = storageIn(temporaryDirectory);
        CoverId id = scaledCoverStorage.store(png(300, 450));

        scaledCoverStorage.remove(id);
        scaledCoverStorage.remove(id);

        assertThat(scaledCoverStorage.load(id, CoverVariant.THUMBNAIL)).isEmpty();
        assertThat(scaledCoverStorage.load(id, CoverVariant.FULL)).isEmpty();
        assertThat(temporaryDirectory.resolve("thumbnails")).isEmptyDirectory();
        assertThat(temporaryDirectory.resolve("covers")).isEmptyDirectory();
    }

    @Test
    void shouldCopyNothingWhenSourceFilesAreMissing() {
        ScaledCoverStorage scaledCoverStorage = storageIn(temporaryDirectory);

        CoverId copy = scaledCoverStorage.copy(new CoverId(UUID.randomUUID()));

        assertThat(scaledCoverStorage.load(copy, CoverVariant.FULL)).isEmpty();
    }
}
