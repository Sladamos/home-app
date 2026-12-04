package com.sladamos.launcher.update;

public class DownloadCancelledException extends RuntimeException {

    public DownloadCancelledException(String message) {
        super(message);
    }
}
