package com.sladamos.book.infrastructure.cover;

import com.sladamos.book.domain.cover.CoverVariant;
import com.sladamos.book.domain.exception.InvalidValueException;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import javax.imageio.ImageIO;
import org.springframework.stereotype.Component;

@Component
public class CoverImageProcessor {

    public static final CoverSize THUMBNAIL_BOUNDS = new CoverSize(200, 300);

    public static final CoverSize FULL_BOUNDS = new CoverSize(800, 1200);

    public Map<CoverVariant, byte[]> scale(byte[] image) {
        BufferedImage original = Optional.ofNullable(image)
                .map(this::decode)
                .orElseThrow(() -> new InvalidValueException("book.validation.cover"));
        Map<CoverVariant, byte[]> variants = new EnumMap<>(CoverVariant.class);
        BufferedImage thumbnail = fitInto(original, THUMBNAIL_BOUNDS);
        BufferedImage full = fitInto(original, FULL_BOUNDS);
        variants.put(CoverVariant.THUMBNAIL, encode(thumbnail));
        variants.put(CoverVariant.FULL, encode(full));
        return variants;
    }

    private BufferedImage decode(byte[] image) {
        try {
            return ImageIO.read(new ByteArrayInputStream(image));
        } catch (IOException exception) {
            throw new InvalidValueException("book.validation.cover");
        }
    }

    private BufferedImage fitInto(BufferedImage original, CoverSize bounds) {
        CoverSize originalSize = new CoverSize(original.getWidth(), original.getHeight());
        CoverSize size = bounds.fit(originalSize);
        BufferedImage scaled = new BufferedImage(size.width(), size.height(), BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = scaled.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        graphics.setColor(Color.WHITE);
        graphics.fillRect(0, 0, size.width(), size.height());
        graphics.drawImage(original, 0, 0, size.width(), size.height(), null);
        graphics.dispose();
        return scaled;
    }

    private byte[] encode(BufferedImage image) {
        try {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            ImageIO.write(image, "jpg", output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
