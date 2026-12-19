import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { NotePageService } from './note-page.service';
import { NoteTreeService } from './note-tree.service';

const API = '/api/organizer';

describe('NoteTreeService', () => {
  let noteTreeService: NoteTreeService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    noteTreeService = TestBed.inject(NoteTreeService);
    TestBed.inject(NotePageService).load();
    const backend = TestBed.inject(HttpTestingController);
    backend.expectOne(`${API}/note-pages`).flush([
      { id: 'flat', title: 'Mieszkanie', pinned: true, parentId: null },
      { id: 'viewing', title: 'Oględziny', pinned: false, parentId: 'flat' },
      { id: 'photos', title: '', pinned: false, parentId: 'viewing' },
      { id: 'study', title: 'Nauka', pinned: false },
    ]);
    backend.expectOne(`${API}/note-page-trash`).flush([]);
  });

  const idsOf = (pages: readonly { readonly id: string }[]) => pages.map(({ id }) => id);

  it('knows the way to a page and everything under it', () => {
    expect(idsOf(noteTreeService.subpagesOf(''))).toEqual(['flat', 'study']);
    expect(idsOf(noteTreeService.pathOf('photos'))).toEqual(['flat', 'viewing']);
    expect(noteTreeService.pathOf('study')).toEqual([]);
    expect(noteTreeService.familyOf('flat')).toEqual(['flat', 'viewing', 'photos']);
    expect(idsOf(noteTreeService.pinned())).toEqual(['flat']);
    expect(noteTreeService.pathOf('gone')).toEqual([]);
  });

  it('unfolds the way to the revealed page and nothing else', () => {
    ['flat', 'viewing', 'photos'].forEach((id) => noteTreeService.toggle(id));

    noteTreeService.reveal('photos');

    expect(noteTreeService.isFolded('flat')).toBe(false);
    expect(noteTreeService.isFolded('viewing')).toBe(false);
    expect(noteTreeService.isFolded('photos')).toBe(true);
    noteTreeService.toggle('photos');
    expect(noteTreeService.isFolded('photos')).toBe(false);
  });
});
