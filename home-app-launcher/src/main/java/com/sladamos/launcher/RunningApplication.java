package com.sladamos.launcher;

import com.sladamos.core.DesktopNoticeSink;
import com.sladamos.core.module.choice.application.ModuleManager;
import java.net.URI;

public interface RunningApplication {

    URI address();

    void showNotices(DesktopNoticeSink sink);

    void letChooseModules(ModuleManager moduleManager);

    void close();
}
