import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ClockService } from '@home-app/shell';
import { translationTesting } from '../../../testing/translation-testing';
import { NoteTextService } from './note-text.service';

describe('NoteTextService', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [translationTesting],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: ClockService, useValue: { today: () => '2026-12-17' } },
      ],
    });
  });

  it.each([
    ['2026-12-18', '18 grudnia'],
    ['2026-12-17', 'dziś'],
    ['2026-12-16', 'wczoraj'],
    ['2026-12-11', '6 dni temu'],
    ['2026-12-10', '10 grudnia'],
    ['2025-12-17', '17 grudnia 2025'],
  ])('tells when a note of %s was added', (day, expected) => {
    expect(TestBed.inject(NoteTextService).added(day)).toBe(expected);
  });
});
