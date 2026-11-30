package com.sladamos.book.infrastructure.cover;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.domain.cover.CoverVariant;
import com.sladamos.book.domain.exception.InvalidValueException;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.Map;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class CoverImageProcessorTest {

    private final CoverImageProcessor coverImageProcessor = new CoverImageProcessor();

    private byte[] png(int width, int height, int type) throws IOException {
        BufferedImage image = new BufferedImage(width, height, type);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return output.toByteArray();
    }

    private BufferedImage decoded(byte[] bytes) throws IOException {
        return ImageIO.read(new ByteArrayInputStream(bytes));
    }

    @Test
    void shouldScaleLargeCoverDownKeepingProportions() throws IOException {
        Map<CoverVariant, byte[]> variants = coverImageProcessor.scale(png(1600, 2000, BufferedImage.TYPE_INT_RGB));

        BufferedImage thumbnail = decoded(variants.get(CoverVariant.THUMBNAIL));
        BufferedImage full = decoded(variants.get(CoverVariant.FULL));
        assertThat(thumbnail.getWidth()).isEqualTo(200);
        assertThat(thumbnail.getHeight()).isEqualTo(250);
        assertThat(full.getWidth()).isEqualTo(800);
        assertThat(full.getHeight()).isEqualTo(1000);
    }

    @Test
    void shouldNotEnlargeSmallCover() throws IOException {
        Map<CoverVariant, byte[]> variants = coverImageProcessor.scale(png(150, 220, BufferedImage.TYPE_INT_RGB));

        assertThat(decoded(variants.get(CoverVariant.THUMBNAIL)).getWidth()).isEqualTo(150);
        assertThat(decoded(variants.get(CoverVariant.FULL)).getHeight()).isEqualTo(220);
    }

    @Test
    void shouldPaintTransparentBackgroundWhite() throws IOException {
        byte[] transparent = png(10, 10, BufferedImage.TYPE_INT_ARGB);

        BufferedImage thumbnail = decoded(coverImageProcessor.scale(transparent).get(CoverVariant.THUMBNAIL));

        Color pixel = new Color(thumbnail.getRGB(5, 5));
        assertThat(pixel.getRed()).isGreaterThan(240);
        assertThat(pixel.getBlue()).isGreaterThan(240);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"not an image"})
    void shouldRejectDataThatIsNotAnImage(String data) {
        byte[] bytes = data == null ? null : data.getBytes();

        assertThatThrownBy(() -> coverImageProcessor.scale(bytes))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.cover");
    }

    @Test
    void shouldRejectBrokenImage() throws IOException {
        byte[] png = png(50, 50, BufferedImage.TYPE_INT_RGB);
        byte[] broken = Arrays.copyOf(png, 40);

        assertThatThrownBy(() -> coverImageProcessor.scale(broken))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.cover");
    }
}
