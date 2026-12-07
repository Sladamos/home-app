package com.sladamos.core;

public record ModuleDescription(String id, String icon, ModuleNames names) {

    public String path() {
        return "/" + id;
    }
}
