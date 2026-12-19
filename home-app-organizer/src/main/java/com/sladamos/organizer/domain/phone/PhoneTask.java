package com.sladamos.organizer.domain.phone;

import java.time.LocalDateTime;

public record PhoneTask(PhoneTaskId id, String text, String description, LocalDateTime writtenAt) {}
