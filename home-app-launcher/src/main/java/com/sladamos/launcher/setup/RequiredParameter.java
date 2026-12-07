package com.sladamos.launcher.setup;

public record RequiredParameter(String name, String value) {

    public String addedTo(String address) {
        String assignment = name + "=";
        if (address.contains("?" + assignment) || address.contains("&" + assignment)) {
            return address;
        }
        String separator = address.contains("?") ? "&" : "?";
        return address + separator + assignment + value;
    }
}
