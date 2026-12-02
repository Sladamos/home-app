package com.sladamos.launcher;

import java.net.URI;

public interface RunningApplication {

    URI address();

    void close();
}
