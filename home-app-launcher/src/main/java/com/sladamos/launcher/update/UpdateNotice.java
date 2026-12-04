package com.sladamos.launcher.update;

public interface UpdateNotice {

    void upToDate(AppVersion installedVersion);

    void checkFailed();
}
