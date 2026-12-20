package com.sladamos.organizer.domain.page;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import com.sladamos.organizer.domain.exception.OrganizerNotFoundException;
import com.sladamos.organizer.domain.exception.OrganizerRuleViolationException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public class NotePageTree {

    private final Map<NotePageId, NotePage> pages;

    public NotePageTree(List<NotePage> pagesInOrder) {
        this.pages = new LinkedHashMap<>();
        pagesInOrder.forEach(page -> pages.put(page.id(), page));
        pagesInOrder.forEach(this::requireWayToTheTop);
    }

    public Set<NotePageId> ids() {
        return Set.copyOf(pages.keySet());
    }

    public List<NotePage> active() {
        return pages.values().stream().filter(this::isActive).toList();
    }

    public NotePage get(NotePageId id) {
        NotePage page = pages.get(id);
        if (page == null) {
            throw new OrganizerNotFoundException("organizer.page.notFound");
        }
        return page;
    }

    public NotePage requireActive(NotePageId id) {
        NotePage page = get(id);
        if (!isActive(page)) {
            throw new OrganizerRuleViolationException("organizer.page.inTrash");
        }
        return page;
    }

    public boolean isActive(NotePage page) {
        return wayToTheTop(page).stream().noneMatch(NotePage::isInTrash);
    }

    public long subpagesInTrashWith(NotePageId id) {
        return pages.values().stream()
                        .map(this::wayToTheTop)
                        .map(way -> way.stream().filter(NotePage::isInTrash).findFirst())
                        .flatMap(Optional::stream)
                        .filter(nearestInTrash -> nearestInTrash.id().equals(id))
                        .count()
                - 1;
    }

    public NotePagePlace lastPlaceIn(Optional<NotePageId> parentId) {
        long position = pages.values().stream()
                .map(NotePage::place)
                .filter(place -> place.parentId().equals(parentId))
                .mapToLong(place -> place.position() + 1)
                .max()
                .orElse(0);
        return new NotePagePlace(parentId, position);
    }

    public List<NotePage> moved(NotePageId id, NotePageTarget target) {
        Optional<NotePageId> parentId = target.parentId();
        NotePage moved = requireActive(id);
        parentId.map(this::requireActive).ifPresent(parent -> requireOutside(parent, id));
        List<NotePage> siblings = new ArrayList<>(active().stream()
                .filter(page -> page.place().parentId().equals(parentId))
                .filter(page -> !page.id().equals(id))
                .toList());
        List<NotePageId> siblingIds = siblings.stream().map(NotePage::id).toList();
        int index = target.beforeId()
                .map(siblingIds::indexOf)
                .filter(found -> found >= 0)
                .orElse(siblings.size());
        siblings.add(index, moved);
        return IntStream.range(0, siblings.size())
                .mapToObj(position -> siblings.get(position).placed(new NotePagePlace(parentId, position)))
                .toList();
    }

    public List<NotePage> fromTheTop() {
        return pages.values().stream()
                .sorted(Comparator.comparingInt(page -> wayToTheTop(page).size()))
                .toList();
    }

    private void requireOutside(NotePage parent, NotePageId id) {
        boolean inside = wayToTheTop(parent).stream().map(NotePage::id).anyMatch(id::equals);
        if (inside) {
            throw new OrganizerRuleViolationException("organizer.page.insideItself");
        }
    }

    private List<NotePage> wayToTheTop(NotePage page) {
        return Stream.iterate(page, Objects::nonNull, this::parentOf).toList();
    }

    private NotePage parentOf(NotePage page) {
        return page.place().parentId().map(pages::get).orElse(null);
    }

    private void requireWayToTheTop(NotePage page) {
        Set<NotePageId> visited = new HashSet<>();
        Optional<NotePageId> next = Optional.of(page.id());
        while (next.isPresent()) {
            NotePage current = pages.get(next.get());
            if (current == null || !visited.add(current.id())) {
                throw new InvalidOrganizerValueException("organizer.validation.contents");
            }
            next = current.place().parentId();
        }
    }
}
