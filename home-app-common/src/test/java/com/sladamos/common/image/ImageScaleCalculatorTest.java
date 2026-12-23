package com.sladamos.common.image;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.stream.Stream;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ImageScaleCalculatorTest {

    private final ImageScaleCalculator imageScaleCalculator = new ImageScaleCalculator();

    private static final int MAX_COVER_WIDTH = 200;

    private static final int MAX_COVER_HEIGHT = 300;

    @ParameterizedTest
    @MethodSource("shouldCalculateScaleProperlyArgs")
    void shouldCalculateScaleProperly(int width, int height, double expectedScale) {
        double scale = imageScaleCalculator.calculateScale(
                new ImageSize(width, height), new ImageSize(MAX_COVER_WIDTH, MAX_COVER_HEIGHT));

        assertThat(scale).isEqualTo(expectedScale);
    }

    public Stream<Arguments> shouldCalculateScaleProperlyArgs() {
        return Stream.of(
                Arguments.of(MAX_COVER_WIDTH, MAX_COVER_HEIGHT, 1.0),
                Arguments.of(MAX_COVER_WIDTH, 2 * MAX_COVER_HEIGHT, 0.5),
                Arguments.of(2 * MAX_COVER_WIDTH, MAX_COVER_HEIGHT, 0.5),
                Arguments.of(MAX_COVER_WIDTH / 4, MAX_COVER_HEIGHT / 2, 2.0),
                Arguments.of(MAX_COVER_WIDTH * 2, MAX_COVER_HEIGHT * 4, 0.25));
    }
}
