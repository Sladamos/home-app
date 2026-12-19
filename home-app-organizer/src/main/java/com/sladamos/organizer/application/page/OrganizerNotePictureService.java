package com.sladamos.organizer.application.page;

import com.sladamos.organizer.application.PutOutcome;
import com.sladamos.organizer.domain.exception.OrganizerNotFoundException;
import com.sladamos.organizer.domain.page.NotePicture;
import com.sladamos.organizer.domain.page.NotePictureId;
import com.sladamos.organizer.domain.page.NotePictureRepository;
import com.sladamos.organizer.domain.page.NotePictureStorage;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OrganizerNotePictureService {

    private static final int DAYS_FOR_AN_UNUSED_PICTURE = 1;

    private final NotePictureRepository notePictureRepository;
    private final NotePictureStorage notePictureStorage;
    private final Clock clock;

    public OrganizerNotePictureService(
            NotePictureRepository notePictureRepository,
            NotePictureStorage notePictureStorage,
            @Qualifier("organizerClock") Clock clock) {
        this.notePictureRepository = notePictureRepository;
        this.notePictureStorage = notePictureStorage;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public byte[] picture(NotePictureId id) {
        Optional<byte[]> content = notePictureRepository.contains(id) ? notePictureStorage.load(id) : Optional.empty();
        return content.orElseThrow(() -> new OrganizerNotFoundException("organizer.page.pictureNotFound"));
    }

    public PutOutcome put(AddNotePictureCommand command) {
        if (notePictureRepository.contains(command.id())) {
            return PutOutcome.ALREADY_EXISTED;
        }
        LocalDate today = LocalDate.now(clock);
        notePictureRepository.save(new NotePicture(command.id(), today));
        notePictureStorage.store(command.id(), command.content());
        return PutOutcome.CREATED;
    }

    public void purgeUnused() {
        LocalDate lastDay = LocalDate.now(clock).minusDays(DAYS_FOR_AN_UNUSED_PICTURE);
        List<NotePicture> unused = notePictureRepository.unusedAddedBefore(lastDay);
        unused.stream().map(NotePicture::id).forEach(this::removeForGood);
    }

    private void removeForGood(NotePictureId id) {
        notePictureStorage.remove(id);
        notePictureRepository.remove(id);
    }
}
