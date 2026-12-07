package com.sladamos.launcher.update;

import java.util.List;

public record CoreOffer(PublishedRelease release, List<String> notes, Runnable later) {}
