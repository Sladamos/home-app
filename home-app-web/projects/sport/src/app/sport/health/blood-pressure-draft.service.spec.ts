import { TestBed } from '@angular/core/testing';
import { BloodPressureDraft, BloodPressureDraftService } from './blood-pressure-draft.service';

describe('BloodPressureDraftService', () => {
  let bloodPressureDraftService: BloodPressureDraftService;

  beforeEach(() => {
    bloodPressureDraftService = TestBed.inject(BloodPressureDraftService);
  });

  function filled(change: Partial<BloodPressureDraft>): BloodPressureDraft {
    const draft = {
      day: '2026-12-26',
      time: '7:05',
      systolic: '128',
      diastolic: '82',
      pulse: '64',
    };
    return { ...draft, ...change };
  }

  it('starts at the current minute', () => {
    const now = new Date(2026, 11, 26, 7, 5);

    expect(bloodPressureDraftService.empty(now, '2026-12-26')).toEqual({
      day: '2026-12-26',
      time: '07:05',
      systolic: '',
      diastolic: '',
      pulse: '',
    });
  });

  it('turns a draft into a reading, with or without the pulse', () => {
    expect(bloodPressureDraftService.errorsOf(filled({}))).toEqual({});
    expect(bloodPressureDraftService.planOf(filled({}))).toEqual({
      measuredAt: '2026-12-26T07:05:00',
      systolic: 128,
      diastolic: 82,
      pulse: 64,
    });
    expect(bloodPressureDraftService.planOf(filled({ pulse: ' ' })).pulse).toBeNull();
  });

  it('shows a reading the way it is typed', () => {
    const reading = {
      id: 'a',
      measuredAt: '2026-12-26T21:40:00',
      systolic: 130,
      diastolic: 85,
      pulse: null,
    };

    expect(bloodPressureDraftService.draftOf(reading)).toEqual({
      day: '2026-12-26',
      time: '21:40',
      systolic: '130',
      diastolic: '85',
      pulse: '',
    });
  });

  it.each([
    [{ systolic: '49' }, { systolic: 'sport.validation.systolic' }],
    [{ systolic: '301' }, { systolic: 'sport.validation.systolic' }],
    [{ diastolic: '29' }, { diastolic: 'sport.validation.diastolic' }],
    [{ diastolic: '128' }, { diastolic: 'sport.validation.diastolic' }],
    [{ pulse: '24' }, { pulse: 'sport.validation.pulse' }],
    [{ pulse: '251' }, { pulse: 'sport.validation.pulse' }],
    [{ time: '24:00' }, { time: 'sport.validation.bloodPressureTime' }],
    [{ time: '7.05' }, { time: 'sport.validation.bloodPressureTime' }],
    [{ day: '' }, { day: 'sport.validation.bloodPressureTime' }],
  ])('refuses %o', (change, errors) => {
    expect(bloodPressureDraftService.errorsOf(filled(change))).toEqual(errors);
  });

  it('accepts the limits', () => {
    const lowest = filled({ systolic: '50', diastolic: '30', pulse: '25' });
    const highest = filled({ systolic: '300', diastolic: '200', pulse: '250' });

    expect(bloodPressureDraftService.errorsOf(lowest)).toEqual({});
    expect(bloodPressureDraftService.errorsOf(highest)).toEqual({});
  });
});
