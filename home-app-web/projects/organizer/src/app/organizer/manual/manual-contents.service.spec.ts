import { TestBed } from '@angular/core/testing';
import { ManualContentsService, OutlineItem, OutlineSource } from './manual-contents.service';

const PAGES: Readonly<Record<string, number>> = { safety: 1, cleaning: 4, filter: 5 };

const SOURCE: OutlineSource = {
  pageOf: (destination) =>
    typeof destination === 'string' && destination in PAGES
      ? Promise.resolve(PAGES[destination])
      : Promise.reject(new Error('unknown')),
};

function item(title: string, dest: string | null, items: readonly OutlineItem[] = []): OutlineItem {
  return { title, dest, items };
}

describe('ManualContentsService', () => {
  const manualContentsService = TestBed.inject(ManualContentsService);

  it('lists chapters and their parts with pages', async () => {
    const outline = [
      item('Bezpieczeństwo', 'safety'),
      item(' Czyszczenie ', 'cleaning', [item('Filtr', 'filter')]),
    ];

    expect(await manualContentsService.contentsOf(outline, SOURCE)).toEqual([
      { title: 'Bezpieczeństwo', level: 0, page: 1 },
      { title: 'Czyszczenie', level: 0, page: 4 },
      { title: 'Filtr', level: 1, page: 5 },
    ]);
  });

  it('leaves out chapters without a title or a page and keeps their parts', async () => {
    const outline = [
      item('', 'safety'),
      item('Zepsuty', 'nowhere', [item('Filtr', 'filter')]),
      item('Strona producenta', null),
    ];

    expect(await manualContentsService.contentsOf(outline, SOURCE)).toEqual([
      { title: 'Filtr', level: 1, page: 5 },
    ]);
  });

  it('knows the chapter of the shown page', () => {
    const contents = [
      { title: 'a', level: 0, page: 2 },
      { title: 'b', level: 0, page: 4 },
      { title: 'c', level: 1, page: 4 },
    ];

    expect(manualContentsService.chapterOn(contents, 1)).toBe(-1);
    expect(manualContentsService.chapterOn(contents, 3)).toBe(0);
    expect(manualContentsService.chapterOn(contents, 4)).toBe(1);
    expect(manualContentsService.chapterOn(contents, 9)).toBe(2);
  });
});
