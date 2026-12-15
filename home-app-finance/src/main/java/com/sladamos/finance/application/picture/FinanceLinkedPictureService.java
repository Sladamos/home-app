package com.sladamos.finance.application.picture;

import com.sladamos.finance.domain.picture.LinkedPicture;
import com.sladamos.finance.domain.picture.LinkedPictures;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class FinanceLinkedPictureService {

    private final LinkedPictures linkedPictures;

    public FinanceLinkedPictureService(LinkedPictures linkedPictures) {
        this.linkedPictures = linkedPictures;
    }

    public Optional<LinkedPicture> pictureAt(String link) {
        return linkedPictures.download(link);
    }
}
