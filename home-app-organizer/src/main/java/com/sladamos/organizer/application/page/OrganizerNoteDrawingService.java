package com.sladamos.organizer.application.page;

import com.sladamos.organizer.application.PutOutcome;
import com.sladamos.organizer.domain.exception.OrganizerNotFoundException;
import com.sladamos.organizer.domain.page.NoteDrawing;
import com.sladamos.organizer.domain.page.NoteDrawingContent;
import com.sladamos.organizer.domain.page.NoteDrawingId;
import com.sladamos.organizer.domain.page.NoteDrawingRepository;
import com.sladamos.organizer.domain.page.NoteDrawingStorage;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OrganizerNoteDrawingService {

    private static final int DAYS_FOR_AN_UNUSED_DRAWING = 1;

    private final NoteDrawingRepository noteDrawingRepository;
    private final NoteDrawingStorage noteDrawingStorage;
    private final Clock clock;

    public OrganizerNoteDrawingService(
            NoteDrawingRepository noteDrawingRepository,
            NoteDrawingStorage noteDrawingStorage,
            @Qualifier("organizerClock") Clock clock) {
        this.noteDrawingRepository = noteDrawingRepository;
        this.noteDrawingStorage = noteDrawingStorage;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public NoteDrawingContent drawing(NoteDrawingId id) {
        Optional<NoteDrawingContent> content =
                noteDrawingRepository.contains(id) ? noteDrawingStorage.load(id) : Optional.empty();
        return content.orElseThrow(() -> new OrganizerNotFoundException("organizer.page.drawingNotFound"));
    }

    public PutOutcome put(AddNoteDrawingCommand command) {
        if (noteDrawingRepository.contains(command.id())) {
            return PutOutcome.ALREADY_EXISTED;
        }
        LocalDate today = LocalDate.now(clock);
        noteDrawingRepository.save(new NoteDrawing(command.id(), today));
        noteDrawingStorage.store(command.id(), command.content());
        return PutOutcome.CREATED;
    }

    public void purgeUnused() {
        LocalDate lastDay = LocalDate.now(clock).minusDays(DAYS_FOR_AN_UNUSED_DRAWING);
        List<NoteDrawing> unused = noteDrawingRepository.unusedAddedBefore(lastDay);
        unused.stream().map(NoteDrawing::id).forEach(this::removeForGood);
    }

    private void removeForGood(NoteDrawingId id) {
        noteDrawingStorage.remove(id);
        noteDrawingRepository.remove(id);
    }
}
