package com.sladamos.core.guest.api;

import java.util.List;

public record PutGuestRequest(String name, List<String> modules) {}
