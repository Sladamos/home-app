package com.sladamos.book.infrastructure.lookup;

import java.net.URI;

public interface LinkGuard {

    boolean allows(URI uri);
}
