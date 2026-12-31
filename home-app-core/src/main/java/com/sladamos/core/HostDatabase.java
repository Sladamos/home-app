package com.sladamos.core;

import java.util.Optional;

public interface HostDatabase {

    Optional<SharedHost> current();
}
