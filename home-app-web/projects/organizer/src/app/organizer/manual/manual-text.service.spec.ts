import { TestBed } from '@angular/core/testing';
import { translationTesting } from '../../../testing/translation-testing';
import { ManualTextService } from './manual-text.service';

describe('ManualTextService', () => {
  let manualTextService: ManualTextService;

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [translationTesting] });
    manualTextService = TestBed.inject(ManualTextService);
  });

  it.each([
    [{ link: 'https://www.bosch.pl/a.pdf', fileName: 'a.pdf' }, 'a.pdf', ''],
    [{ link: '', fileName: 'a.pdf' }, 'a.pdf', ''],
    [
      { link: 'https://www.bosch.pl/A.PDF?v=2', fileName: '' },
      'Instrukcja',
      'Pobierze się z bosch.pl',
    ],
    [{ link: 'https://www.dyson.pl/pomoc/v11', fileName: '' }, 'Instrukcja', 'dyson.pl'],
  ])('describes %o', (manual, name, source) => {
    expect(manualTextService.name(manual)).toBe(name);
    expect(manualTextService.source(manual)).toBe(source);
  });
});
