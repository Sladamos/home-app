package com.sladamos.book.infrastructure.cover;

public record CoverSize(int width, int height) {

    public CoverSize fit(CoverSize original) {
        double widthRatio = (double) width / original.width();
        double heightRatio = (double) height / original.height();
        double fittingRatio = Math.min(widthRatio, heightRatio);
        double ratio = Math.min(1.0, fittingRatio);
        int scaledWidth = scaled(original.width(), ratio);
        int scaledHeight = scaled(original.height(), ratio);
        return new CoverSize(scaledWidth, scaledHeight);
    }

    private int scaled(int side, double ratio) {
        long rounded = Math.round(side * ratio);
        return Math.max(1, (int) rounded);
    }
}
