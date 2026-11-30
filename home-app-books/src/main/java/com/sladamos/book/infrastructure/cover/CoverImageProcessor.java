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

    public static final int THUMBNAIL_WIDTH = 200;

    public static final int THUMBNAIL_HEIGHT = 300;

    public static final int FULL_WIDTH = 800;

    public static final int FULL_HEIGHT = 1200;

    public Map<CoverVariant, byte[]> scale(byte[] image) {
        BufferedImage original = Optional.ofNullable(image)
                .map(this::decode)
                .orElseThrow(() -> new InvalidValueException("book.validation.cover"));
        Map<CoverVariant, byte[]> variants = new EnumMap<>(CoverVariant.class);
        variants.put(CoverVariant.THUMBNAIL, encode(fitInto(original, THUMBNAIL_WIDTH, THUMBNAIL_HEIGHT)));
        variants.put(CoverVariant.FULL, encode(fitInto(original, FULL_WIDTH, FULL_HEIGHT)));
        return variants;
    }

    private BufferedImage decode(byte[] image) {
        try {
            return ImageIO.read(new ByteArrayInputStream(image));
        } catch (IOException exception) {
            throw new InvalidValueException("book.validation.cover");
        }
    }

    private BufferedImage fitInto(BufferedImage original, int maxWidth, int maxHeight) {
        double scale = Math.min(
                1.0, Math.min((double) maxWidth / original.getWidth(), (double) maxHeight / original.getHeight()));
        int width = Math.max(1, (int) Math.round(original.getWidth() * scale));
        int height = Math.max(1, (int) Math.round(original.getHeight() * scale));
        BufferedImage scaled = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = scaled.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        graphics.setColor(Color.WHITE);
        graphics.fillRect(0, 0, width, height);
        graphics.drawImage(original, 0, 0, width, height, null);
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
