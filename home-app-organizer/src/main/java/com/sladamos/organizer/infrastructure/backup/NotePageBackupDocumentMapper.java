package com.sladamos.organizer.infrastructure.backup;

import com.sladamos.organizer.domain.contents.NoteContents;
import com.sladamos.organizer.domain.page.NoteDrawing;
import com.sladamos.organizer.domain.page.NoteDrawingId;
import com.sladamos.organizer.domain.page.NotePage;
import com.sladamos.organizer.domain.page.NotePageContent;
import com.sladamos.organizer.domain.page.NotePageDocument;
import com.sladamos.organizer.domain.page.NotePageDocumentReader;
import com.sladamos.organizer.domain.page.NotePageId;
import com.sladamos.organizer.domain.page.NotePagePlace;
import com.sladamos.organizer.domain.page.NotePageState;
import com.sladamos.organizer.domain.page.NotePageTitle;
import com.sladamos.organizer.domain.page.NotePicture;
import com.sladamos.organizer.domain.page.NotePictureId;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;

@Component
public class NotePageBackupDocumentMapper {

    private final NotePageDocumentReader notePageDocumentReader;

    public NotePageBackupDocumentMapper(NotePageDocumentReader notePageDocumentReader) {
        this.notePageDocumentReader = notePageDocumentReader;
    }

    public List<NotePageBackupDocument> pageDocuments(NoteContents contents) {
        Map<NotePageId, NotePageContent> written = contents.pageContents().stream()
                .collect(Collectors.toMap(NotePageContent::pageId, Function.identity()));
        return contents.pages().stream()
                .map(page -> document(page, written.get(page.id())))
                .toList();
    }

    public List<NotePictureBackupDocument> pictureDocuments(NoteContents contents) {
        return contents.pictures().stream()
                .map(picture -> new NotePictureBackupDocument(picture.id().value(), picture.addedOn()))
                .toList();
    }

    public List<NoteDrawingBackupDocument> drawingDocuments(NoteContents contents) {
        return contents.drawings().stream()
                .map(drawing -> new NoteDrawingBackupDocument(drawing.id().value(), drawing.addedOn()))
                .toList();
    }

    public List<NoteDrawing> drawings(List<NoteDrawingBackupDocument> documents) {
        return known(documents)
                .map(document -> new NoteDrawing(new NoteDrawingId(document.id()), document.addedOn()))
                .toList();
    }

    public List<NotePage> pages(List<NotePageBackupDocument> documents) {
        return known(documents).map(this::page).toList();
    }

    public List<NotePageContent> contents(List<NotePageBackupDocument> documents) {
        return known(documents).map(this::content).toList();
    }

    public List<NotePicture> pictures(List<NotePictureBackupDocument> documents) {
        return known(documents)
                .map(document -> new NotePicture(new NotePictureId(document.id()), document.addedOn()))
                .toList();
    }

    private <T> Stream<T> known(List<T> documents) {
        return Stream.ofNullable(documents).flatMap(List::stream);
    }

    private NotePageBackupDocument document(NotePage page, NotePageContent content) {
        return new NotePageBackupDocument(
                page.id().value(),
                page.place().parentId().map(NotePageId::value).orElse(null),
                page.place().position(),
                page.title().value(),
                page.state().pinned(),
                page.state().trashedOn().orElse(null),
                content.document().json(),
                content.revision());
    }

    private NotePage page(NotePageBackupDocument document) {
        Optional<NotePageId> parentId = Optional.ofNullable(document.parentId()).map(NotePageId::new);
        return new NotePage(
                new NotePageId(document.id()),
                new NotePageTitle(document.title()),
                new NotePagePlace(parentId, document.position()),
                new NotePageState(document.pinned(), Optional.ofNullable(document.trashedOn())));
    }

    private NotePageContent content(NotePageBackupDocument document) {
        NotePageDocument read = notePageDocumentReader.read(document.document());
        return new NotePageContent(new NotePageId(document.id()), read, document.revision());
    }
}
