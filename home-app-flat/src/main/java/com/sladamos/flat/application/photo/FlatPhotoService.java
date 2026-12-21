package com.sladamos.flat.application.photo;

import com.sladamos.flat.application.FlatTransactional;
import com.sladamos.flat.domain.exception.FlatNotFoundException;
import com.sladamos.flat.domain.exception.FlatRuleViolationException;
import com.sladamos.flat.domain.flat.FlatRepository;
import com.sladamos.flat.domain.photo.FlatPhoto;
import com.sladamos.flat.domain.photo.FlatPhotoContent;
import com.sladamos.flat.domain.photo.FlatPhotoId;
import com.sladamos.flat.domain.photo.FlatPhotoPurpose;
import com.sladamos.flat.domain.photo.FlatPhotoRepository;
import org.springframework.stereotype.Service;

@Service
@FlatTransactional
public class FlatPhotoService {

    private static final int MOST_PHOTOS = 30;

    private final FlatPhotoRepository flatPhotoRepository;
    private final FlatRepository flatRepository;

    public FlatPhotoService(FlatPhotoRepository flatPhotoRepository, FlatRepository flatRepository) {
        this.flatPhotoRepository = flatPhotoRepository;
        this.flatRepository = flatRepository;
    }

    @FlatTransactional(readOnly = true)
    public FlatPhotoContent content(FlatPhotoId id) {
        return flatPhotoRepository
                .contentOf(id)
                .orElseThrow(() -> new FlatNotFoundException("flat.photo.notFound"));
    }

    public void add(AddFlatPhotoCommand command) {
        FlatPhoto photo = command.photo();
        flatRepository.get(photo.flatId());
        if (flatPhotoRepository.contentOf(photo.id()).isPresent()) {
            return;
        }
        if (photo.purpose() == FlatPhotoPurpose.FLOOR_PLAN) {
            flatPhotoRepository.removeFloorPlansOf(photo.flatId());
        } else if (flatPhotoRepository.galleryCount(photo.flatId()) >= MOST_PHOTOS) {
            throw new FlatRuleViolationException("flat.photo.tooMany");
        }
        flatPhotoRepository.add(photo, command.content());
    }

    public void remove(FlatPhotoId id) {
        flatPhotoRepository.remove(id);
    }
}
