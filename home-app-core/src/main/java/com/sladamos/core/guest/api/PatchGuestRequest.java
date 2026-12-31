package com.sladamos.core.guest.api;

import java.util.List;

public record PatchGuestRequest(String name, List<String> modules, Boolean blocked) {}
