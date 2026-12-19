package com.sladamos.organizer.infrastructure.persistence;

import com.sladamos.organizer.domain.page.NotePicture;
import com.sladamos.organizer.domain.page.NotePictureId;
import com.sladamos.organizer.domain.page.NotePictureRepository;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Repository;

@Repository
public class JpaNotePictureRepository implements NotePictureRepository {

    private final NotePictureJpaEntityRepository notePictureJpaEntityRepository;

    public JpaNotePictureRepository(NotePictureJpaEntityRepository notePictureJpaEntityRepository) {
        this.notePictureJpaEntityRepository = notePictureJpaEntityRepository;
    }

    @Override
    public List<NotePicture> all() {
        return notePictureJpaEntityRepository.findAllByOrderById().stream()
                .map(this::toPicture)
                .toList();
    }

    @Override
    public boolean contains(NotePictureId id) {
        return notePictureJpaEntityRepository.existsById(id.value());
    }

    @Override
    public List<NotePicture> unusedAddedBefore(LocalDate day) {
        return notePictureJpaEntityRepository.findUnusedAddedBefore(day).stream()
                .map(this::toPicture)
                .toList();
    }

    @Override
    public void save(NotePicture picture) {
        NotePictureJpaEntity entity = new NotePictureJpaEntity(picture.id().value(), picture.addedOn());
        notePictureJpaEntityRepository.saveAndFlush(entity);
    }

    @Override
    public void remove(NotePictureId id) {
        notePictureJpaEntityRepository.deleteById(id.value());
        notePictureJpaEntityRepository.flush();
    }

    private NotePicture toPicture(NotePictureJpaEntity entity) {
        return new NotePicture(new NotePictureId(entity.getId()), entity.getAddedOn());
    }
}
