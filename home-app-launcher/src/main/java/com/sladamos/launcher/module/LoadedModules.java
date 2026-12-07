package com.sladamos.launcher.module;

import java.io.IOException;
import java.net.URLClassLoader;
import java.util.List;

public record LoadedModules(URLClassLoader classLoader, List<String> webLocations) implements AutoCloseable {

    @Override
    public void close() throws IOException {
        classLoader.close();
    }
}
