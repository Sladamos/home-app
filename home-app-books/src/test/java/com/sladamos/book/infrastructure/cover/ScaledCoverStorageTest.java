package com.sladamos.book.infrastructure.cover;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.domain.cover.CoverId;
import com.sladamos.book.domain.cover.CoverVariant;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LocalCoverStorageTest {

    @TempDir
    private Path temporaryDirectory;

    private LocalCoverStorage storageIn(Path directory) {
        return new LocalCoverStorage(directory, new CoverImageProcessor());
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
        LocalCoverStorage localCoverStorage = storageIn(coverDirectory);

        CoverId id = localCoverStorage.store(png(1000, 1500));

        assertThat(widthOf(localCoverStorage.load(id, CoverVariant.THUMBNAIL).orElseThrow()))
                .isEqualTo(200);
        assertThat(widthOf(localCoverStorage.load(id, CoverVariant.FULL).orElseThrow()))
                .isEqualTo(800);
        assertThat(coverDirectory.resolve(id.value() + "-thumbnail.jpg")).exists();
        assertThat(coverDirectory.resolve(id.value() + "-full.jpg")).exists();
    }

    @Test
    void shouldCopyCoverUnderNewId() throws IOException {
        LocalCoverStorage localCoverStorage = storageIn(temporaryDirectory);
        CoverId source = localCoverStorage.store(png(300, 450));

        CoverId copy = localCoverStorage.copy(source);
        localCoverStorage.remove(source);

        assertThat(copy).isNotEqualTo(source);
        assertThat(localCoverStorage.load(copy, CoverVariant.THUMBNAIL)).isPresent();
        assertThat(localCoverStorage.load(copy, CoverVariant.FULL)).isPresent();
    }

    @Test
    void shouldRemoveBothVariantsAndIgnoreMissingCover() throws IOException {
        LocalCoverStorage localCoverStorage = storageIn(temporaryDirectory);
        CoverId id = localCoverStorage.store(png(300, 450));

        localCoverStorage.remove(id);
        localCoverStorage.remove(id);

        assertThat(localCoverStorage.load(id, CoverVariant.THUMBNAIL)).isEmpty();
        assertThat(localCoverStorage.load(id, CoverVariant.FULL)).isEmpty();
        assertThat(temporaryDirectory).isEmptyDirectory();
    }

    @Test
    void shouldCopyNothingWhenSourceFilesAreMissing() {
        LocalCoverStorage localCoverStorage = storageIn(temporaryDirectory);

        CoverId copy = localCoverStorage.copy(new CoverId(UUID.randomUUID()));

        assertThat(localCoverStorage.load(copy, CoverVariant.FULL)).isEmpty();
    }

    @Test
    void shouldReportFileSystemFailures() throws IOException {
        Path blockingFile = Files.writeString(temporaryDirectory.resolve("blocked"), "file, not a directory");
        byte[] cover = png(10, 10);
        assertThatThrownBy(() -> storageIn(blockingFile).store(cover)).isInstanceOf(UncheckedIOException.class);

        LocalCoverStorage localCoverStorage = storageIn(temporaryDirectory);
        CoverId id = new CoverId(UUID.randomUUID());
        Path fullCoverAsDirectory = Files.createDirectory(temporaryDirectory.resolve(id.value() + "-full.jpg"));
        Files.writeString(fullCoverAsDirectory.resolve("inside"), "keeps the directory non-empty");

        assertThatThrownBy(() -> localCoverStorage.load(id, CoverVariant.FULL))
                .isInstanceOf(UncheckedIOException.class);
        assertThatThrownBy(() -> localCoverStorage.remove(id)).isInstanceOf(UncheckedIOException.class);
    }
}
