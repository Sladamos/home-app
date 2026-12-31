package com.sladamos.trips.application.stay;

import java.util.Optional;

public record StayTextChanges(Optional<String> address, Optional<String> link, Optional<String> note) {}
