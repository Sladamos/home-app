package com.sladamos.common.image;

import org.springframework.stereotype.Component;

@Component
public class ImageScaleCalculator {

    public double calculateScale(ImageSize original, ImageSize largest) {
        double widthRatio = (double) largest.width() / original.width();
        double heightRatio = (double) largest.height() / original.height();
        return Math.min(widthRatio, heightRatio);
    }
}
