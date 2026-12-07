package com.sladamos.launcher.update;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class BundleProgressTest {

    private final List<Integer> shownPercents = new ArrayList<>();

    @Test
    void countsEveryPartByItsSizeInOneProgress() {
        BundleProgress bundleProgress = new BundleProgress(shownPercents::add, 400);

        DownloadProgress library = bundleProgress.nextPart(100);
        library.downloaded(50);
        library.downloaded(100);
        DownloadProgress core = bundleProgress.nextPart(300);
        core.downloaded(0);
        core.downloaded(100);

        assertThat(shownPercents).containsExactly(12, 25, 25, 100);
    }

    @Test
    void showsTheWholeProgressOfASinglePart() {
        BundleProgress bundleProgress = new BundleProgress(shownPercents::add, 300);

        DownloadProgress core = bundleProgress.nextPart(300);
        core.downloaded(0);
        core.downloaded(33);
        core.downloaded(100);

        assertThat(shownPercents).containsExactly(0, 33, 100);
    }

    @Test
    void showsAFinishedDownloadWhenNothingHasAnySize() {
        BundleProgress bundleProgress = new BundleProgress(shownPercents::add, 0);

        bundleProgress.nextPart(0).downloaded(40);

        assertThat(shownPercents).containsExactly(100);
    }
}
