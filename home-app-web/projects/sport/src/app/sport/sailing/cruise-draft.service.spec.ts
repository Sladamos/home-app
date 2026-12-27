import { TestBed } from '@angular/core/testing';
import { Cruise } from '../data/sport-models';
import { CruiseDraft, CruiseDraftService } from './cruise-draft.service';

describe('CruiseDraftService', () => {
  let cruiseDraftService: CruiseDraftService;
  let draft: CruiseDraft;

  beforeEach(() => {
    cruiseDraftService = TestBed.inject(CruiseDraftService);
    draft = {
      ...cruiseDraftService.empty('2026-12-24'),
      name: ' Bałtyk ',
      to: '2026-12-30',
      yacht: 'Zawisza',
      hours: '62',
      nightHours: '14',
    };
  });

  it('starts today as crew and keeps a one-day cruise when the end is empty', () => {
    const empty = cruiseDraftService.empty('2026-12-24');

    expect(empty.from).toBe('2026-12-24');
    expect(empty.role).toBe('CREW');
    expect(cruiseDraftService.planOf({ ...draft, to: '' }).to).toBe('2026-12-24');
  });

  it('turns a draft into a plan with whole hours and trimmed texts', () => {
    expect(cruiseDraftService.planOf(draft)).toEqual({
      name: 'Bałtyk',
      from: '2026-12-24',
      to: '2026-12-30',
      yacht: 'Zawisza',
      role: 'CREW',
      skipper: '',
      crew: '',
      hours: 62,
      nightHours: 14,
    });
    expect(cruiseDraftService.planOf({ ...draft, hours: '', nightHours: '' }).hours).toBeNull();
  });

  it('needs a name, a start and an end that is not before it', () => {
    expect(cruiseDraftService.errorsOf(draft)).toEqual({});
    expect(cruiseDraftService.errorsOf({ ...draft, name: ' ' }).name).toBe(
      'sport.validation.cruiseName',
    );
    expect(cruiseDraftService.errorsOf({ ...draft, from: '' }).from).toBe(
      'sport.validation.cruisePeriod',
    );
    expect(cruiseDraftService.errorsOf({ ...draft, to: '2026-12-23' }).to).toBe(
      'sport.sailing.errors.endBeforeStart',
    );
  });

  it('needs whole hours and no more at night than in all', () => {
    expect(cruiseDraftService.errorsOf({ ...draft, hours: '6,5' }).hours).toBe(
      'sport.validation.cruiseHours',
    );
    expect(cruiseDraftService.errorsOf({ ...draft, nightHours: '63' }).nightHours).toBe(
      'sport.validation.cruiseNightHours',
    );
    expect(cruiseDraftService.errorsOf({ ...draft, hours: '', nightHours: '2' }).nightHours).toBe(
      'sport.validation.cruiseNightHours',
    );
  });

  it('reads a cruise back into a draft', () => {
    const cruise: Cruise = {
      id: 'c',
      ...cruiseDraftService.planOf(draft),
      hours: null,
      waypoints: [],
      logbook: [],
    };

    expect(cruiseDraftService.draftOf(cruise)).toEqual({
      ...draft,
      name: 'Bałtyk',
      hours: '',
    });
  });
});
