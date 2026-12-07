package com.sladamos.launcher.update;

public record UpdateBundle(ChosenUpdate chosen, BundleOfferView view, Runnable later) {}
