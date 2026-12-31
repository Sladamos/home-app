package com.sladamos.core.guest.application;

import java.util.List;

public record GuestsView(
        boolean available, String hostName, List<ShareableModuleView> modules, List<GuestView> guests) {}
