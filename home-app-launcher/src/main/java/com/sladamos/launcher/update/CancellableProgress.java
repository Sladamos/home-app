package com.sladamos.launcher.update;

import java.util.concurrent.atomic.AtomicBoolean;

public class CancellableProgress implements DownloadProgress {

    private final DownloadProgress downloadProgress;
    private final AtomicBoolean cancelled = new AtomicBoolean();

    public CancellableProgress(DownloadProgress downloadProgress) {
        this.downloadProgress = downloadProgress;
    }

    public void cancel() {
        cancelled.set(true);
    }

    public boolean cancelled() {
        return cancelled.get();
    }

    @Override
    public void downloaded(int percent) {
        if (cancelled.get()) {
            throw new DownloadCancelledException("The download was cancelled at " + percent + "%");
        }
        downloadProgress.downloaded(percent);
    }
}
