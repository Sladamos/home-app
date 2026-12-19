package com.sladamos.organizer.application.page;

import com.sladamos.organizer.domain.page.NotePage;
import com.sladamos.organizer.domain.page.NotePageContent;
import com.sladamos.organizer.domain.page.NotePageContentRepository;
import com.sladamos.organizer.domain.page.NotePageId;
import com.sladamos.organizer.domain.page.NotePageMatch;
import com.sladamos.organizer.domain.page.NotePageRepository;
import com.sladamos.organizer.domain.page.NotePageTree;
import com.sladamos.organizer.domain.page.SearchedWords;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OrganizerNotePageContentService {

    private final NotePageRepository notePageRepository;
    private final NotePageContentRepository notePageContentRepository;
    private final NotePageViewMapper notePageViewMapper;

    public OrganizerNotePageContentService(
            NotePageRepository notePageRepository,
            NotePageContentRepository notePageContentRepository,
            NotePageViewMapper notePageViewMapper) {
        this.notePageRepository = notePageRepository;
        this.notePageContentRepository = notePageContentRepository;
        this.notePageViewMapper = notePageViewMapper;
    }

    @Transactional(readOnly = true)
    public NotePageContentView content(NotePageId id) {
        NotePageTree tree = notePageRepository.tree();
        NotePage page = tree.requireActive(id);
        NotePageContent content = notePageContentRepository.get(id);
        return notePageViewMapper.contentViewOf(page, content);
    }

    public NotePageRevisionView write(WriteNotePageCommand command) {
        NotePageTree tree = notePageRepository.tree();
        NotePage page = tree.requireActive(command.id());
        NotePageContent content = notePageContentRepository.getToChange(command.id());
        boolean alreadyWritten = page.title().equals(command.title())
                && content.document().json().equals(command.document().json());
        if (alreadyWritten) {
            return new NotePageRevisionView(content.revision());
        }
        NotePageContent changed = content.changed(command.document(), command.revision());
        notePageContentRepository.save(changed);
        notePageRepository.save(page.titled(command.title()));
        return new NotePageRevisionView(changed.revision());
    }

    @Transactional(readOnly = true)
    public List<FoundNotePageView> search(String text) {
        SearchedWords words = new SearchedWords(text);
        if (words.isEmpty()) {
            return List.of();
        }
        Map<NotePageId, NotePageMatch> matches = notePageContentRepository.matching(words).stream()
                .collect(Collectors.toMap(NotePageMatch::pageId, Function.identity()));
        NotePageTree tree = notePageRepository.tree();
        return tree.active().stream()
                .filter(page -> matches.containsKey(page.id()))
                .sorted(Comparator.comparing(page -> !page.title().contains(words)))
                .map(page -> notePageViewMapper.foundViewOf(matches.get(page.id()), words))
                .toList();
    }
}
