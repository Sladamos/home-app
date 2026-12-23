package com.sladamos.common.image;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.ImageIO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class ImageCoverResizer {

    private static final Logger log = LoggerFactory.getLogger(ImageCoverResizer.class);

    private final ImageScaleCalculator imageScaleCalculator;

    public ImageCoverResizer(ImageScaleCalculator imageScaleCalculator) {
        this.imageScaleCalculator = imageScaleCalculator;
    }

    public byte[] resizeImage(ImageParameters imageParameters) throws IOException {
        BufferedImage originalImage = ImageIO.read(new ByteArrayInputStream(imageParameters.originalBytes()));
        if (originalImage == null) {
            log.error("Image could not be resized");
            return imageParameters.originalBytes();
        }

        int originalWidth = originalImage.getWidth();
        int originalHeight = originalImage.getHeight();

        ImageSize original = new ImageSize(originalWidth, originalHeight);
        ImageSize largest = new ImageSize(imageParameters.maxCoverWidth(), imageParameters.maxCoverHeight());
        double scale = imageScaleCalculator.calculateScale(original, largest);

        log.info("Scaling image with: [scale: {}]", scale);

        int newWidth = (int) (originalWidth * scale);
        int newHeight = (int) (originalHeight * scale);

        ImageSize scaled = new ImageSize(newWidth, newHeight);
        BufferedImage resized = createResizedImage(originalImage, scaled);

        return saveToJpg(resized);
    }

    private BufferedImage createResizedImage(BufferedImage originalImage, ImageSize scaled) {
        BufferedImage resized = new BufferedImage(scaled.width(), scaled.height(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = resized.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2d.drawImage(originalImage, 0, 0, scaled.width(), scaled.height(), null);
        g2d.dispose();
        return resized;
    }

    private byte[] saveToJpg(BufferedImage resized) throws IOException {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        ImageIO.write(resized, "jpg", outputStream);
        return outputStream.toByteArray();
    }
}
