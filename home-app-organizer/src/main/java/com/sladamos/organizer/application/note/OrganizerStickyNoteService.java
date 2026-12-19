package com.sladamos.organizer.application.note;

import com.sladamos.organizer.application.PutOutcome;
import com.sladamos.organizer.domain.note.StickyNote;
import com.sladamos.organizer.domain.note.StickyNoteId;
import com.sladamos.organizer.domain.note.StickyNoteOrder;
import com.sladamos.organizer.domain.note.StickyNoteRepository;
import com.sladamos.organizer.domain.note.StickyNoteState;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OrganizerStickyNoteService {

    private final StickyNoteRepository stickyNoteRepository;
    private final StickyNoteViewMapper stickyNoteViewMapper;
    private final Clock clock;

    public OrganizerStickyNoteService(
            StickyNoteRepository stickyNoteRepository,
            StickyNoteViewMapper stickyNoteViewMapper,
            @Qualifier("organizerClock") Clock clock) {
        this.stickyNoteRepository = stickyNoteRepository;
        this.stickyNoteViewMapper = stickyNoteViewMapper;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<StickyNoteView> all() {
        return stickyNoteRepository.active().stream()
                .map(stickyNoteViewMapper::viewOf)
                .toList();
    }

    @Transactional(readOnly = true)
    public StickyNoteView stickyNote(StickyNoteId id) {
        StickyNote stickyNote = stickyNoteRepository.get(id);
        return stickyNoteViewMapper.viewOf(stickyNote);
    }

    public PutOutcome put(PutStickyNoteCommand command) {
        Optional<StickyNote> existing = stickyNoteRepository.findById(command.id());
        StickyNote stickyNote =
                existing.map(known -> known.edited(command.content())).orElseGet(() -> added(command));
        stickyNoteRepository.save(stickyNote);
        return existing.isPresent() ? PutOutcome.ALREADY_EXISTED : PutOutcome.CREATED;
    }

    public void order(StickyNoteOrder order) {
        Map<StickyNoteId, StickyNote> active =
                stickyNoteRepository.active().stream().collect(Collectors.toMap(StickyNote::id, Function.identity()));
        List<StickyNote> ordered = order.noteIds().stream()
                .map(active::get)
                .filter(Objects::nonNull)
                .toList();
        IntStream.range(0, ordered.size())
                .mapToObj(position -> ordered.get(position).movedTo(position))
                .forEach(stickyNoteRepository::save);
    }

    private StickyNote added(PutStickyNoteCommand command) {
        LocalDate today = LocalDate.now(clock);
        long position = stickyNoteRepository.firstFreePosition();
        StickyNoteState state = new StickyNoteState(position, today, Optional.empty());
        return new StickyNote(command.id(), command.content(), state);
    }
}
