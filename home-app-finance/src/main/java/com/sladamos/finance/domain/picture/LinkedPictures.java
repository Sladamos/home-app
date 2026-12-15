package com.sladamos.finance.domain.picture;

import java.util.Optional;

public interface LinkedPictures {

    Optional<LinkedPicture> download(String link);
}
