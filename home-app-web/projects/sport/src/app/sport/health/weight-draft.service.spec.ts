import { TestBed } from '@angular/core/testing';
import { translationTesting } from '../../../testing/translation-testing';
import { Weight } from '../data/sport-models';
import { WeightDraftService } from './weight-draft.service';

describe('WeightDraftService', () => {
  let weightDraftService: WeightDraftService;
  const weights: readonly Weight[] = [{ id: 'monday', day: '2026-12-21', grams: 84300 }];

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [translationTesting] });
    weightDraftService = TestBed.inject(WeightDraftService);
  });

  it('shows a weight the way it is typed', () => {
    expect(weightDraftService.draftOf(weights[0])).toEqual({
      id: 'monday',
      day: '2026-12-21',
      kilograms: '84,3',
    });
  });

  it('turns kilograms into grams', () => {
    const draft = { id: 'new', day: '2026-12-26', kilograms: '83,95' };

    expect(weightDraftService.errorsOf(draft, weights)).toEqual({});
    expect(weightDraftService.planOf(draft)).toEqual({ day: '2026-12-26', grams: 83950 });
  });

  it('keeps one weight a day', () => {
    const another = { id: 'new', day: '2026-12-21', kilograms: '84' };
    const same = { id: 'monday', day: '2026-12-21', kilograms: '84' };

    expect(weightDraftService.errorsOf(another, weights)).toEqual({ day: 'sport.weight.dayTaken' });
    expect(weightDraftService.errorsOf(same, weights)).toEqual({});
  });

  it.each(['', '19,999', '400,001', 'abc'])('refuses the weight %o', (kilograms) => {
    const draft = { id: 'new', day: '2026-12-26', kilograms };

    expect(weightDraftService.errorsOf(draft, weights)).toEqual({
      kilograms: 'sport.validation.weight',
    });
  });

  it('accepts the weights at the limits and asks for a day', () => {
    expect(
      weightDraftService.errorsOf({ id: 'a', day: '2026-12-26', kilograms: '20' }, []),
    ).toEqual({});
    expect(
      weightDraftService.errorsOf({ id: 'a', day: '2026-12-26', kilograms: '400' }, []),
    ).toEqual({});
    expect(weightDraftService.errorsOf({ id: 'a', day: '', kilograms: '80' }, [])).toEqual({
      day: 'sport.validation.weightDay',
    });
  });
});
