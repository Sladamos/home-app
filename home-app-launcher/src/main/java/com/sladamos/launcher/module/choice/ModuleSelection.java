package com.sladamos.launcher.module.choice;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class ModuleSelection {

    private final List<ModuleOption> options;
    private final Set<String> chosenBefore;
    private final Set<String> checked;

    public ModuleSelection(List<ModuleOption> options) {
        this.options = List.copyOf(options);
        this.chosenBefore = options.stream()
                .filter(ModuleOption::chosen)
                .map(ModuleOption::id)
                .collect(Collectors.toUnmodifiableSet());
        this.checked = new HashSet<>(chosenBefore);
    }

    public List<ModuleOption> options() {
        return options;
    }

    public boolean isChecked(String moduleId) {
        return checked.contains(moduleId);
    }

    public void check(String moduleId, boolean chosen) {
        boolean canBeChosen = options.stream().anyMatch(option -> option.id().equals(moduleId) && option.available());
        if (!canBeChosen) {
            return;
        }
        boolean lastChecked = checked.size() == 1 && checked.contains(moduleId);
        if (chosen) {
            checked.add(moduleId);
        } else if (!lastChecked) {
            checked.remove(moduleId);
        }
    }

    public List<ModuleOption> checkedOptions() {
        return options.stream().filter(option -> checked.contains(option.id())).toList();
    }

    public boolean hasChanges() {
        return !checked.equals(chosenBefore);
    }

    public boolean canBeSaved() {
        return !checked.isEmpty();
    }

    public long downloadBytes() {
        List<ModuleOption> checkedOptions = checkedOptions();
        return checkedOptions.stream()
                .filter(option -> option.installedVersion().isEmpty())
                .mapToLong(ModuleOption::downloadBytes)
                .sum();
    }
}
