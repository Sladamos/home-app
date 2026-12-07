package com.sladamos.core;

public record ModuleDescription(String id, ModuleLook look, ModuleNames names) {

    public String path() {
        return "/" + id;
    }
}
