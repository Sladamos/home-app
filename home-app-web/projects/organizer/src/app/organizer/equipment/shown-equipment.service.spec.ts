import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { ClockService } from '@home-app/shell';
import { TaskSearchService } from '../shared/task-search.service';
import { warrantyOf } from '../warranty/warranty-testing';
import { WarrantyService } from '../warranty/warranty.service';
import { equipmentOf } from './equipment-testing';
import { EquipmentService } from './equipment.service';
import { ShownEquipmentService } from './shown-equipment.service';

describe('ShownEquipmentService', () => {
  const equipment = [
    equipmentOf('Żelazko'),
    equipmentOf('Pralka', {
      model: 'Bosch WGB244',
      serialNumber: 'FD 0506',
      entries: [{ id: 'e', day: '2026-11-22', text: 'Wyczyszczony filtr' }],
    }),
    equipmentOf('Łódka', { description: 'Stoi w garażu' }),
    equipmentOf('Lampa'),
  ];
  const warranties = [
    warrantyOf('krótka', '2027-07-14', { equipmentId: 'Pralka' }),
    warrantyOf('długa', '2030-07-14', { equipmentId: 'Pralka' }),
    warrantyOf('stara', '2026-01-01', { equipmentId: 'Lampa' }),
    warrantyOf('obca', '2031-01-01'),
  ];
  let shownEquipmentService: ShownEquipmentService;
  let taskSearchService: TaskSearchService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        { provide: ClockService, useValue: { today: () => '2026-12-19' } },
        { provide: WarrantyService, useValue: { warranties: signal(warranties) } },
        { provide: EquipmentService, useValue: { equipment: signal(equipment) } },
      ],
    });
    shownEquipmentService = TestBed.inject(ShownEquipmentService);
    taskSearchService = TestBed.inject(TaskSearchService);
  });

  it('shows equipment in the order of the alphabet', () => {
    const names = shownEquipmentService.found().map(({ name }) => name);

    expect(names).toEqual(['Lampa', 'Łódka', 'Pralka', 'Żelazko']);
  });

  it.each([
    ['zelaz', ['Żelazko']],
    ['wgb', ['Pralka']],
    ['0506', ['Pralka']],
    ['garaz', ['Łódka']],
    ['filtr', ['Pralka']],
    ['rower', []],
  ])('finds %s in names, models, numbers, descriptions and entries', (query, expected) => {
    taskSearchService.query.set(query);

    expect(shownEquipmentService.found().map(({ name }) => name)).toEqual(expected);
  });

  it('knows all warranties of the equipment, those that ended last', () => {
    const names = shownEquipmentService.warrantiesOf('Pralka').map(({ name }) => name);

    expect(names).toEqual(['krótka', 'długa']);
  });

  it('shows the warranty that lasts the longest and none when all ended', () => {
    expect(shownEquipmentService.lastingWarrantyOf('Pralka')?.name).toBe('długa');
    expect(shownEquipmentService.lastingWarrantyOf('Lampa')).toBeUndefined();
    expect(shownEquipmentService.lastingWarrantyOf('Żelazko')).toBeUndefined();
  });
});
