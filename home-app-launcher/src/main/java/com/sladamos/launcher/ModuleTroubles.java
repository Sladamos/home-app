package com.sladamos.launcher;

import java.util.ArrayList;
import java.util.List;

public class ModuleTroubles {

    private final List<ModuleTrouble> troubles = new ArrayList<>();

    public synchronized void add(ModuleTrouble moduleTrouble) {
        troubles.add(moduleTrouble);
    }

    public synchronized List<ModuleTrouble> all() {
        return List.copyOf(troubles);
    }
}
