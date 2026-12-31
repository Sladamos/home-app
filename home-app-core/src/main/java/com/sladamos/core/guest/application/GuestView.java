package com.sladamos.core.guest.application;

import java.util.List;
import java.util.UUID;

public record GuestView(UUID id, String name, boolean blocked, List<String> modules) {}
