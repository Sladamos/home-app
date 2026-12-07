package com.sladamos.launcher.update;

public class BundleProgress {

    private static final int WHOLE = 100;

    private final DownloadProgress overallProgress;
    private final long totalBytes;
    private long startedBytes;

    public BundleProgress(DownloadProgress overallProgress, long totalBytes) {
        this.overallProgress = overallProgress;
        this.totalBytes = totalBytes;
    }

    public DownloadProgress nextPart(long partBytes) {
        long partStart = startedBytes;
        startedBytes += partBytes;
        return percent -> overallProgress.downloaded(percentOf(partStart + partBytes * percent / WHOLE));
    }

    private int percentOf(long doneBytes) {
        if (totalBytes <= 0) {
            return WHOLE;
        }
        return (int) (doneBytes * WHOLE / totalBytes);
    }
}
