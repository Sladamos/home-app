import { TestBed } from '@angular/core/testing';
import { ChecklistChangesService } from './checklist-changes.service';
import { ChecklistItem } from './checklist-models';

const MILK = { id: 'milk', text: 'Mleko', checked: false, position: 0 };
const BREAD = { id: 'bread', text: 'Chleb', checked: true, position: 1 };
const EGGS = { id: 'eggs', text: 'Jajka', checked: false, position: 2 };
const ITEMS = [MILK, BREAD, EGGS];

describe('ChecklistChangesService', () => {
  let checklistChangesService: ChecklistChangesService;

  beforeEach(() => {
    checklistChangesService = TestBed.inject(ChecklistChangesService);
  });

  function idsOf(items: readonly ChecklistItem[]): readonly string[] {
    return items.map(({ id }) => id);
  }

  it('adds new items at the end in their order', () => {
    const changes = { tea: { text: 'Herbata' }, salt: { text: 'Sól' } };

    const changed = checklistChangesService.applied(ITEMS, changes);

    expect(idsOf(changed)).toEqual(['milk', 'bread', 'eggs', 'tea', 'salt']);
    expect(changed[3]).toEqual({ id: 'tea', text: 'Herbata', checked: false, position: 3 });
  });

  it('ticks, renames and removes, and leaves an unknown item alone', () => {
    const changes = {
      milk: { checked: true, text: 'Mleko 2%' },
      eggs: null,
      gone: { checked: true },
    };

    const changed = checklistChangesService.applied(ITEMS, changes);

    expect(changed).toEqual([{ ...MILK, checked: true, text: 'Mleko 2%' }, BREAD]);
  });

  it('takes any change back', () => {
    const changes = { milk: { checked: true }, eggs: null, tea: { text: 'Herbata' } };
    const changed = checklistChangesService.applied(ITEMS, changes);

    const back = checklistChangesService.reverse(ITEMS, changes);

    expect(checklistChangesService.applied(changed, back)).toEqual(ITEMS);
  });

  it('puts an item in the place of another one, in both directions', () => {
    const down = checklistChangesService.moving(ITEMS, { movedId: 'milk', replacedId: 'eggs' });
    expect(idsOf(checklistChangesService.applied(ITEMS, down))).toEqual(['bread', 'eggs', 'milk']);

    const up = checklistChangesService.moving(ITEMS, { movedId: 'eggs', replacedId: 'milk' });
    expect(idsOf(checklistChangesService.applied(ITEMS, up))).toEqual(['eggs', 'milk', 'bread']);
  });

  it('starts a list over without touching items that wait', () => {
    expect(checklistChangesService.unticking(ITEMS)).toEqual({ bread: { checked: false } });
  });

  it('reads pasted lines as items without bullets and empty lines', () => {
    const pasted = '- Mleko\r\n\r\n  • Chleb  \n* Jajka 10 szt.\n–5 stopni\n';

    expect(checklistChangesService.linesOf(pasted)).toEqual([
      'Mleko',
      'Chleb',
      'Jajka 10 szt.',
      '–5 stopni',
    ]);
  });

  it('says why lines cannot be added', () => {
    const many = Array.from({ length: 198 }, (_, index) => `Pozycja ${index}`);

    expect(checklistChangesService.problemOf(ITEMS, ['Sól', 'Cukier'])).toBe('');
    expect(checklistChangesService.problemOf(ITEMS, many)).toBe(
      'organizer.validation.checklistItems',
    );
    expect(checklistChangesService.problemOf(ITEMS, ['n'.repeat(201)])).toBe(
      'organizer.validation.checklistItem',
    );
  });
});
