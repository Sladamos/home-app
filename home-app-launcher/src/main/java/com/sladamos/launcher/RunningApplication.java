package com.sladamos.launcher;

import com.sladamos.core.DesktopNoticeSink;
import java.net.URI;

public interface RunningApplication {

    URI address();

    void showNotices(DesktopNoticeSink sink);

    void close();
}
