package com.sladamos.launcher.update;

public class ChangedPercent implements DownloadProgress {

    private final DownloadProgress downloadProgress;
    private int lastPercent = -1;

    public ChangedPercent(DownloadProgress downloadProgress) {
        this.downloadProgress = downloadProgress;
    }

    @Override
    public void downloaded(int percent) {
        if (percent != lastPercent) {
            lastPercent = percent;
            downloadProgress.downloaded(percent);
        }
    }
}
