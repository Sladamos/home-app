import { TestBed } from '@angular/core/testing';
import { translationTesting } from '../../../testing/translation-testing';
import { NOTE_BLOCKS } from './editor/note-blocks';
import { NoteGuideService } from './note-guide.service';

describe('NoteGuideService', () => {
  let noteGuideService: NoteGuideService;

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [translationTesting] });
    noteGuideService = TestBed.inject(NoteGuideService);
  });

  function rowOf(title: string) {
    return noteGuideService.blocks().find((row) => row.title === title);
  }

  it('tells the name and the shortcut of a block', () => {
    expect(rowOf('Tabela')).toMatchObject({ command: '/tabela', shortcuts: [] });
    expect(rowOf('Kod')).toMatchObject({ command: '/kod', shortcuts: ['```'] });
    expect(rowOf('Obrazek')).toMatchObject({ command: '/obrazek', shortcuts: ['Ctrl+V'] });
  });

  it('keeps the three headings in one row', () => {
    expect(rowOf('Nagłówek')).toMatchObject({
      command: '/nagłówek',
      shortcuts: ['#', '##', '###'],
    });
    expect(rowOf('Nagłówek 1')).toBeUndefined();
  });

  it('tells about every block that can be added, only plain text needs no telling', () => {
    const names = noteGuideService.blocks().flatMap(({ names }) => names);

    expect(names).toEqual(NOTE_BLOCKS.map(({ name }) => name).filter((name) => name !== 'text'));
  });
});
