import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { translationTesting } from '../../../testing/translation-testing';
import { ConfirmService } from '../../core/confirm/confirm.service';
import { ToastService } from '../../core/toast/toast.service';
import { BookView } from '../data/book-models';
import { BookDialogService } from './book-dialog.service';
import { BookEditorService } from './book-editor.service';

const BOOK = '/api/books/b1';

const dune: BookView = {
  id: 'b1',
  title: 'Dune',
  authors: { authorship: 'NAMED', names: ['Frank Herbert'] },
  details: { genres: [], rating: 3, favorite: false, coverColor: '#6d28d9' },
  copy: { status: 'ON_SHELF' },
  reading: { status: 'NOT_READ' },
};

describe('BookEditorService', () => {
  let editor: BookEditorService;
  let http: HttpTestingController;
  let confirmService: ConfirmService;
  let bookDialogService: BookDialogService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [translationTesting],
      providers: [provideHttpClient(), provideHttpClientTesting(), BookEditorService],
    });
    editor = TestBed.inject(BookEditorService);
    http = TestBed.inject(HttpTestingController);
    confirmService = TestBed.inject(ConfirmService);
    bookDialogService = TestBed.inject(BookDialogService);
    bookDialogService.openBook('b1');
    editor.open('b1');
    http.expectOne(BOOK).flush(dune);
  });

  afterEach(() => http.verify());

  function ignoreShelfRefresh(): void {
    http.match('/api/books/shelves');
    http.match('/api/books/series');
    http.match((request) => request.url === '/api/books');
  }

  it('loads the book as a clean draft', () => {
    expect(editor.loaded()).toBe(true);
    expect(editor.draft().title).toBe('Dune');
    expect(editor.dirty()).toBe(false);
  });

  it('saves only the changed parts and starts clean again', () => {
    editor.changeDraft({ ...editor.draft(), rating: 5 });
    editor.changeReading({ status: 'READING', finishedOn: '' });
    expect(editor.changed()).toEqual(['reading', 'rating']);

    editor.save();
    const patch = http.expectOne(BOOK);
    expect(patch.request.method).toBe('PATCH');
    expect(patch.request.body.reading).toEqual({ status: 'READING' });
    expect(patch.request.body.details.rating).toBe(5);
    expect(patch.request.body.title).toBeUndefined();
    patch.flush(dune);
    http.expectOne(BOOK).flush({
      ...dune,
      details: { ...dune.details, rating: 5 },
      reading: { status: 'READING' },
    });
    ignoreShelfRefresh();

    expect(editor.dirty()).toBe(false);
    expect(TestBed.inject(ToastService).current()?.messageKey).toBe('books.toast.saved');
  });

  it('does not send a draft with wrong fields and points to them', () => {
    editor.changeDraft({ ...editor.draft(), title: '' });

    editor.save();

    expect(editor.invalidFields()).toEqual(['title']);
  });

  it('asks for the borrower before saving a lent copy', () => {
    editor.changeCopy({ status: 'LENT_TO', person: '', since: '2026-11-30' });

    editor.save();

    expect(editor.copyProblem()).toBe('books.copy.problem.person');
    expect(editor.copyEditing()).toBe(true);
  });

  it('keeps the window open with the backend reason when saving fails', () => {
    editor.changeCopy({ status: 'LENT_TO', person: 'Anna', since: '2026-11-30' });

    editor.save();
    http
      .expectOne(BOOK)
      .flush({ messageKey: 'book.copy.lend.notOnShelf' }, { status: 422, statusText: 'Rule' });

    expect(editor.saveProblem()).toBe('book.copy.lend.notOnShelf');
    expect(editor.saving()).toBe(false);
    expect(bookDialogService.current()).not.toBeNull();
  });

  it('closes at once when nothing changed', () => {
    editor.back();

    expect(bookDialogService.current()).toBeNull();
  });

  it('asks before closing with unsaved changes and names them', () => {
    editor.changeDraft({ ...editor.draft(), favorite: true });

    editor.back();

    expect(bookDialogService.current()).not.toBeNull();
    expect(confirmService.current()?.params).toEqual({ title: 'Dune', parts: 'ulubiona' });
    confirmService.confirm();
    expect(bookDialogService.current()).toBeNull();
  });

  it('goes from the form back to the details without asking', () => {
    editor.showForm();
    editor.changeDraft({ ...editor.draft(), title: 'Dune Messiah' });

    editor.back();

    expect(editor.view()).toBe('details');
    expect(confirmService.current()).toBeNull();
  });

  it('moves the book to the trash after confirming and offers undo', () => {
    editor.moveToTrash();
    confirmService.confirm();
    http.expectOne(`${BOOK}/trash`).flush(null);
    ignoreShelfRefresh();

    expect(bookDialogService.current()).toBeNull();
    const toastService = TestBed.inject(ToastService);
    expect(toastService.current()?.messageKey).toBe('books.toast.trashed');

    toastService.undo();
    const restore = http.expectOne(`${BOOK}/trash`);
    expect(restore.request.method).toBe('DELETE');
    restore.flush(null);
    ignoreShelfRefresh();
    expect(toastService.current()?.messageKey).toBe('books.toast.restored');
  });
});
