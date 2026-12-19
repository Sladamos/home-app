import { TestBed } from '@angular/core/testing';
import { ClockService } from '@home-app/shell';
import { EquipmentDraft, EquipmentDraftService } from './equipment-draft.service';
import { equipmentOf } from './equipment-testing';

describe('EquipmentDraftService', () => {
  let equipmentDraftService: EquipmentDraftService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [{ provide: ClockService, useValue: { today: () => '2026-12-19' } }],
    });
    equipmentDraftService = TestBed.inject(EquipmentDraftService);
  });

  function draft(change: Partial<EquipmentDraft> = {}): EquipmentDraft {
    return { ...equipmentDraftService.empty(), name: 'Pralka', ...change };
  }

  it('starts with the purchase made today', () => {
    expect(equipmentDraftService.empty().boughtOn).toBe('2026-12-19');
  });

  it('shows everything that is stored', () => {
    const photo = { id: 'p', url: '/p' };
    const manual = { link: 'https://bosch.pl/a.pdf', fileName: 'a.pdf' };
    const equipment = equipmentOf('Pralka', { model: 'Bosch', photo, manual });

    expect(equipmentDraftService.draftOf(equipment, ['w'])).toEqual({
      name: 'Pralka',
      model: 'Bosch',
      serialNumber: '',
      description: '',
      boughtOn: '',
      manualLink: 'https://bosch.pl/a.pdf',
      photo: { ...photo, content: null },
      manualFile: { name: 'a.pdf', content: null },
      warrantyIds: ['w'],
    });
  });

  it('saves texts without the space around them', () => {
    const { plan } = equipmentDraftService.changeOf(
      'id',
      draft({ name: ' Pralka ', model: ' B ' }),
    );

    expect(plan).toMatchObject({ id: 'id', name: 'Pralka', model: 'B' });
  });

  it.each([
    ['', ''],
    [' https://bosch.pl/a.pdf ', 'https://bosch.pl/a.pdf'],
    ['http://bosch.pl', 'http://bosch.pl'],
    ['www.bosch.pl/a.pdf', 'https://www.bosch.pl/a.pdf'],
  ])('reads the link %s as %s', (manualLink, expected) => {
    const { plan } = equipmentDraftService.changeOf('id', draft({ manualLink }));

    expect(plan.manualLink).toBe(expected);
    expect(equipmentDraftService.errorsOf(draft({ manualLink }))).toEqual({});
  });

  it.each(['to nie link', 'ftp://bosch.pl/a.pdf', 'https://'])('refuses the link %s', (link) => {
    const errors = equipmentDraftService.errorsOf(draft({ manualLink: link }));

    expect(errors).toEqual({ manualLink: 'organizer.validation.manualLink' });
  });

  it('needs a name', () => {
    expect(equipmentDraftService.errorsOf(draft({ name: '  ' }))).toEqual({
      name: 'organizer.error.name',
    });
  });
});
