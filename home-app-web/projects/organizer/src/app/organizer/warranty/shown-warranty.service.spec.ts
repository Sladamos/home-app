import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { ClockService } from '@home-app/shell';
import { equipmentOf } from '../equipment/equipment-testing';
import { EquipmentService } from '../equipment/equipment.service';
import { TaskSearchService } from '../shared/task-search.service';
import { ShownWarrantyService } from './shown-warranty.service';
import { Warranty } from './warranty-models';
import { warrantyOf } from './warranty-testing';
import { WarrantyService } from './warranty.service';

const MONTH = { count: 1, unit: 'MONTH' } as const;

describe('ShownWarrantyService', () => {
  const warranties = [
    warrantyOf('Pralka', '2030-07-14', { shop: 'Media Expert' }),
    warrantyOf('Fotel', '2026-09-10', { shop: 'IKEA' }),
    warrantyOf('Żelazko', '2025-05-06', { shop: 'RTV Euro AGD' }),
    warrantyOf('Słuchawki', '2027-01-05', {
      shop: 'RTV Euro AGD',
      description: 'S/N 5012887',
      reminder: { before: MONTH, day: '2026-12-05' },
    }),
    warrantyOf('Telefon', '2027-03-02', { reminder: { before: MONTH, day: '2027-02-02' } }),
    warrantyOf('Lampa', '2026-12-18', { equipmentId: 'lamp' }),
  ];
  const equipmentNamed = (id: string) => (id === 'lamp' ? equipmentOf('Kinkiet') : undefined);
  let shownWarrantyService: ShownWarrantyService;
  let taskSearchService: TaskSearchService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        { provide: ClockService, useValue: { today: () => '2026-12-18' } },
        { provide: WarrantyService, useValue: { warranties: signal(warranties) } },
        { provide: EquipmentService, useValue: { equipmentOf: equipmentNamed } },
      ],
    });
    shownWarrantyService = TestBed.inject(ShownWarrantyService);
    taskSearchService = TestBed.inject(TaskSearchService);
  });

  function namesOf(shown: readonly Warranty[]): string[] {
    return shown.map(({ name }) => name);
  }

  it('starts with the one that ends first and keeps those that ended apart', () => {
    expect(namesOf(shownWarrantyService.active())).toEqual([
      'Lampa',
      'Słuchawki',
      'Telefon',
      'Pralka',
    ]);
    expect(namesOf(shownWarrantyService.over())).toEqual(['Fotel', 'Żelazko']);
  });

  it.each([
    ['sluchawki', ['Słuchawki']],
    ['media', ['Pralka']],
    ['5012', ['Słuchawki']],
    ['rtv', ['Słuchawki', 'Żelazko']],
    ['kinkiet', ['Lampa']],
    ['rower', []],
  ])('finds %s in names, shops, descriptions and equipment', (query, expected) => {
    taskSearchService.query.set(query);

    const { active, over } = shownWarrantyService;
    expect(namesOf([...active(), ...over()])).toEqual(expected);
  });

  it('marks a warranty from its reminder day until its end', () => {
    const marked = warranties.filter((warranty) => shownWarrantyService.endsSoon(warranty));

    expect(namesOf(marked)).toEqual(['Słuchawki']);
  });

  it('puts warranties in the calendar on their reminder days', () => {
    expect(namesOf(shownWarrantyService.remindedOn('2026-12-05'))).toEqual(['Słuchawki']);
    expect(namesOf(shownWarrantyService.remindedOn('2027-01-05'))).toEqual([]);

    taskSearchService.query.set('pralka');
    expect(namesOf(shownWarrantyService.remindedOn('2026-12-05'))).toEqual([]);
  });

  it('suggests every shop once', () => {
    expect(shownWarrantyService.shops()).toEqual(['IKEA', 'Media Expert', 'RTV Euro AGD']);
  });
});
