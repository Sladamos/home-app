package com.sladamos.book.application.lookup;

import java.util.Optional;

public interface LinkedCovers {

    Optional<FoundCover> download(String link);
}
