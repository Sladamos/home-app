import { TestBed } from '@angular/core/testing';
import { translationTesting } from '../../../testing/translation-testing';
import { Workout } from '../data/sport-models';
import { WorkoutDraft, WorkoutDraftService } from './workout-draft.service';

const WORKOUT: Workout = {
  id: 'w',
  day: '2026-12-21',
  name: 'Push',
  durationSeconds: 3900,
  note: 'Dobrze',
  exercises: [
    {
      exerciseId: 'bench',
      sets: [
        { count: 5, weightGrams: 72500 },
        { count: 8, weightGrams: 0 },
      ],
    },
  ],
};

describe('WorkoutDraftService', () => {
  let workoutDraftService: WorkoutDraftService;

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [translationTesting] });
    workoutDraftService = TestBed.inject(WorkoutDraftService);
  });

  it('turns a workout into a draft and back', () => {
    const draft = workoutDraftService.draftOf(WORKOUT);

    expect(draft).toEqual({
      day: '2026-12-21',
      name: 'Push',
      minutes: '65',
      note: 'Dobrze',
      exercises: [
        {
          exerciseId: 'bench',
          sets: [
            { count: '5', weight: '72,5' },
            { count: '8', weight: '' },
          ],
        },
      ],
    });
    expect(workoutDraftService.planOf(draft)).toEqual({ ...WORKOUT, id: undefined });
  });

  it('keeps a workout without a measured time', () => {
    const draft = workoutDraftService.draftOf({ ...WORKOUT, durationSeconds: null });

    expect(draft.minutes).toBe('');
    expect(workoutDraftService.planOf({ ...draft, name: '  Push  ' })).toMatchObject({
      name: 'Push',
      durationSeconds: null,
    });
  });

  it('accepts a complete draft', () => {
    const draft = workoutDraftService.draftOf(WORKOUT);

    expect(workoutDraftService.errorsOf(draft)).toEqual({});
  });

  it('points at every missing or wrong part', () => {
    const draft: WorkoutDraft = {
      day: '',
      name: ' ',
      minutes: '0',
      note: '',
      exercises: [],
    };

    expect(workoutDraftService.errorsOf(draft)).toEqual({
      day: 'sport.validation.workoutDay',
      name: 'sport.validation.workoutName',
      minutes: 'sport.validation.workoutDuration',
      exercises: 'sport.validation.workoutExercises',
    });
  });

  it('refuses a set without a count or with a wrong weight', () => {
    const wrongSets = (count: string, weight: string): WorkoutDraft => ({
      ...workoutDraftService.draftOf(WORKOUT),
      exercises: [{ exerciseId: 'bench', sets: [{ count, weight }] }],
    });

    expect(workoutDraftService.errorsOf(wrongSets('', '')).sets).toBe(
      'sport.validation.workoutSet',
    );
    expect(workoutDraftService.errorsOf(wrongSets('5', 'dużo')).sets).toBe(
      'sport.validation.workoutSet',
    );
    expect(workoutDraftService.errorsOf(wrongSets('3601', '0')).sets).toBeDefined();
    expect(workoutDraftService.errorsOf(wrongSets('5', '1000,5')).sets).toBeDefined();
    expect(workoutDraftService.errorsOf(wrongSets('3600', '999,5')).sets).toBeUndefined();
  });

  it('refuses an exercise without sets', () => {
    const draft: WorkoutDraft = {
      ...workoutDraftService.draftOf(WORKOUT),
      exercises: [{ exerciseId: 'bench', sets: [] }],
    };

    expect(workoutDraftService.errorsOf(draft).sets).toBe('sport.validation.workoutSet');
  });

  it('adds up the volume of a draft as it is typed', () => {
    const draft = workoutDraftService.draftOf(WORKOUT);
    const typing: WorkoutDraft = {
      ...draft,
      exercises: [
        { exerciseId: 'bench', sets: [...draft.exercises[0].sets, { count: '', weight: '' }] },
      ],
    };

    expect(workoutDraftService.volumeKilograms(typing)).toBe(362.5);
    expect(workoutDraftService.setOf({ count: '5', weight: '72,5' })).toEqual({
      count: 5,
      weightGrams: 72500,
    });
    expect(workoutDraftService.setOf({ count: 'x', weight: '' })).toBeNull();
  });
});
