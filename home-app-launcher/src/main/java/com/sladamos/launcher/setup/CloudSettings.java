package com.sladamos.launcher.setup;

public record CloudSettings(DatabaseSettings database, CoverStorageSettings coverStorage, boolean coversInCloud) {}
