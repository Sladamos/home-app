package com.sladamos.launcher;

import java.awt.Image;
import java.awt.Toolkit;
import java.net.URL;

public class HamsterImage {

    private static final String HAMSTER = "/hamster.png";

    public Image full() {
        URL imageLocation = getClass().getResource(HAMSTER);
        return Toolkit.getDefaultToolkit().getImage(imageLocation);
    }

    public Image scaledTo(int size) {
        Image image = full();
        return image.getScaledInstance(size, size, Image.SCALE_SMOOTH);
    }
}
