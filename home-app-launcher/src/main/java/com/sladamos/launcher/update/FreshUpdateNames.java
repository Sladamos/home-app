package com.sladamos.launcher.update;

import java.util.List;
import java.util.stream.Collectors;

public class FreshUpdateNames {

    public String namesOf(List<FreshUpdate> freshUpdates) {
        return freshUpdates.stream()
                .map(freshUpdate ->
                        freshUpdate.name() + " " + freshUpdate.version().text())
                .collect(Collectors.joining(", "));
    }
}
