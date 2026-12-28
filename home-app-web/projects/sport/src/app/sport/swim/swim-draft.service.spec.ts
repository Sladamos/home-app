import { TestBed } from '@angular/core/testing';
import { translationTesting } from '../../../testing/translation-testing';
import { Swim } from '../data/sport-models';
import { SwimDraft, SwimDraftService } from './swim-draft.service';

describe('SwimDraftService', () => {
  let swimDraftService: SwimDraftService;
  const lake: Swim = {
    id: 'lake',
    day: '2026-08-02',
    place: 'Jezioro',
    poolLength: null,
    distance: 1200,
    durationSeconds: 1500,
    style: 'BREASTSTROKE',
    note: 'Zimna woda',
  };

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [translationTesting] });
    swimDraftService = TestBed.inject(SwimDraftService);
  });

  function filled(change: Partial<SwimDraft>): SwimDraft {
    return {
      ...swimDraftService.empty('2026-12-26', undefined),
      distance: '1500',
      time: '32:30',
      ...change,
    };
  }

  it('starts where the last swim was', () => {
    expect(swimDraftService.empty('2026-12-26', lake)).toEqual({
      day: '2026-12-26',
      place: 'Jezioro',
      poolLength: null,
      distance: '',
      time: '',
      style: 'BREASTSTROKE',
      note: '',
    });
    expect(swimDraftService.empty('2026-12-26', undefined).poolLength).toBe(25);
  });

  it('shows a swim the way it is typed', () => {
    expect(swimDraftService.draftOf(lake)).toEqual({
      day: '2026-08-02',
      place: 'Jezioro',
      poolLength: null,
      distance: '1200',
      time: '25:00',
      style: 'BREASTSTROKE',
      note: 'Zimna woda',
    });
  });

  it('turns a filled draft into a swim', () => {
    const plan = swimDraftService.planOf(filled({ place: ' Basen OSiR ', note: ' ' }));

    expect(swimDraftService.errorsOf(filled({}))).toEqual({});
    expect(plan).toEqual({
      day: '2026-12-26',
      place: 'Basen OSiR',
      poolLength: 25,
      distance: 1500,
      durationSeconds: 1950,
      style: 'FRONT_CRAWL',
      note: '',
    });
  });

  it.each(['', '0', '30001', '15.5', 'abc'])('refuses the distance %o', (distance) => {
    expect(swimDraftService.errorsOf(filled({ distance }))).toEqual({
      distance: 'sport.validation.swimDistance',
    });
  });

  it('accepts the distances at the limits', () => {
    expect(swimDraftService.errorsOf(filled({ distance: '1' }))).toEqual({});
    expect(swimDraftService.errorsOf(filled({ distance: '30000' }))).toEqual({});
  });

  it.each(['', '0:00', '25:00:01', '32:75'])('refuses the time %o', (time) => {
    expect(swimDraftService.errorsOf(filled({ time }))).toEqual({
      time: 'sport.validation.swimDuration',
    });
  });

  it('asks for a day', () => {
    expect(swimDraftService.errorsOf(filled({ day: '' }))).toEqual({
      day: 'sport.validation.swimDay',
    });
  });
});
