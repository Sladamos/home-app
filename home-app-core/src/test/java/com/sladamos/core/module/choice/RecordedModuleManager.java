package com.sladamos.core.module.choice;

import com.sladamos.core.ModuleNames;
import com.sladamos.core.module.choice.application.ModuleManager;
import com.sladamos.core.module.choice.application.OfferedModule;
import com.sladamos.core.module.choice.application.OfferedModules;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

public class RecordedModuleManager implements ModuleManager {

    private final Set<String> chosen = new TreeSet<>(Set.of("books", "finance"));
    private int restarts;

    public int restarts() {
        return restarts;
    }

    @Override
    public OfferedModules offered() {
        return new OfferedModules(
                Stream.of("books", "finance", "organizer").map(this::module).toList(), true);
    }

    @Override
    public void turnOn(String moduleId) {
        chosen.add(moduleId);
    }

    @Override
    public void turnOff(String moduleId) {
        chosen.remove(moduleId);
    }

    @Override
    public void restart() {
        restarts++;
    }

    private OfferedModule module(String id) {
        boolean installed = !id.equals("organizer");
        ModuleNames names = new ModuleNames("Moduł " + id, "Module " + id);
        return new OfferedModule(id, names, "1.2.0", "2.5.0", installed, 3_000_000, chosen.contains(id), true);
    }
}
