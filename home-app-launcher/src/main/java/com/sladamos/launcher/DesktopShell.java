package com.sladamos.launcher;

import java.net.URI;

public interface DesktopShell {

    void starting();

    void welcome(RunningApplication runningApplication);

    void open(URI address);

    FailureAnswer startFailed(StartFailureReason reason);
}
