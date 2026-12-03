package com.sladamos.book.application.lookup;

import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class LinkedCoverService {

    private final LinkedCovers linkedCovers;

    public LinkedCoverService(LinkedCovers linkedCovers) {
        this.linkedCovers = linkedCovers;
    }

    public Optional<FoundCover> coverAt(String link) {
        return linkedCovers.download(link);
    }
}
