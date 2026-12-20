import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ToastService } from '@home-app/shell';
import { translationTesting } from '../../../../testing/translation-testing';
import { NotePageWritingService } from '../note-page-writing.service';
import { NotePageService } from '../note-page.service';
import { NoteExportService } from './note-export.service';
import { NotePaperService } from './note-paper.service';

const API = '/api/organizer';
const PAGES = [
  { id: 'flat', title: 'Mieszkanie', pinned: false },
  { id: 'study', title: ' ', pinned: true },
  { id: 'viewing', title: 'Oględziny', pinned: false, parentId: 'flat' },
];

describe('NoteExportService', () => {
  const print = vi.fn();
  let noteExportService: NoteExportService;
  let backend: HttpTestingController;

  beforeEach(async () => {
    print.mockReset().mockResolvedValue(undefined);
    TestBed.configureTestingModule({
      imports: [translationTesting],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: NotePaperService, useValue: { print } },
      ],
    });
    noteExportService = TestBed.inject(NoteExportService);
    backend = TestBed.inject(HttpTestingController);
    TestBed.inject(NotePageService).load();
    backend.expectOne(`${API}/note-pages`).flush(PAGES);
    backend.expectOne(`${API}/note-page-trash`).flush([]);
    const opening = TestBed.inject(NotePageWritingService).open('flat');
    backend
      .expectOne(`${API}/note-pages/flat/content`)
      .flush({ title: 'Mieszkanie', document: 'old', revision: 1 });
    await opening;
  });

  afterEach(() => {
    TestBed.inject(NotePageWritingService).close();
    backend.verify();
  });

  it('offers the page with its subpages only when it has any', () => {
    expect(noteExportService.scopesOf('flat')).toEqual(['PAGE', 'FAMILY', 'ALL']);
    expect(noteExportService.scopesOf('viewing')).toEqual(['PAGE', 'ALL']);
  });

  it('prints the open page as it is written now, saved or not', async () => {
    TestBed.inject(NotePageWritingService).change({ title: 'Dom', document: 'new' });

    await noteExportService.export('PAGE', 'flat');

    expect(print).toHaveBeenCalledExactlyOnceWith('Dom', [{ title: 'Dom', document: 'new' }]);
  });

  it('prints subpages right after their parent, under a common name', async () => {
    const exporting = noteExportService.export('ALL', 'flat');
    expect(noteExportService.exporting()).toBe(true);
    backend
      .expectOne(`${API}/note-pages/study/content`)
      .flush({ title: '', document: 'study', revision: 1 });
    backend
      .expectOne(`${API}/note-pages/viewing/content`)
      .flush({ title: 'Oględziny', document: 'viewing', revision: 1 });
    await exporting;

    expect(print).toHaveBeenCalledExactlyOnceWith('Notatki', [
      { title: 'Mieszkanie', document: 'old' },
      { title: 'Oględziny', document: 'viewing' },
      { title: 'Bez nazwy', document: 'study' },
    ]);
    expect(noteExportService.exporting()).toBe(false);
  });

  it('prints nothing when a page cannot be read, and says so', async () => {
    const exporting = noteExportService.export('FAMILY', 'flat');
    backend.expectOne(`${API}/note-pages/viewing/content`).error(new ProgressEvent('offline'));
    await exporting;

    expect(print).not.toHaveBeenCalled();
    expect(noteExportService.exporting()).toBe(false);
    expect(TestBed.inject(ToastService).current()?.messageKey).toBe('organizer.error.offline');
  });
});
