package com.sladamos.core.module.choice.application;

public interface ModuleManager {

    OfferedModules offered();

    void turnOn(String moduleId);

    void turnOff(String moduleId);

    void restart();
}
