import { TestBed } from '@angular/core/testing';
import { translationTesting } from '../../../testing/translation-testing';
import { ExerciseKind, TrainingPlan } from '../data/sport-models';
import { PlanDraft, PlanDraftService } from './plan-draft.service';

const KINDS: Readonly<Record<string, ExerciseKind>> = { bench: 'WEIGHTED', plank: 'TIMED' };
const kindOf = (exerciseId: string): ExerciseKind => KINDS[exerciseId] ?? 'WEIGHTED';

const PLAN: TrainingPlan = {
  id: 'p',
  name: 'PPL',
  active: true,
  days: [
    {
      name: 'Push',
      weekday: 'MONDAY',
      exercises: [
        {
          exerciseId: 'bench',
          sets: 4,
          countFrom: 5,
          countTo: 6,
          countStep: 1,
          weightStepGrams: 2500,
        },
        {
          exerciseId: 'plank',
          sets: 3,
          countFrom: 60,
          countTo: 90,
          countStep: 10,
          weightStepGrams: 0,
        },
      ],
    },
  ],
};

describe('PlanDraftService', () => {
  let planDraftService: PlanDraftService;

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [translationTesting] });
    planDraftService = TestBed.inject(PlanDraftService);
  });

  it('turns a plan into a draft and back, with the step in kilograms or in counts', () => {
    const draft = planDraftService.draftOf(PLAN, kindOf);

    expect(draft.days[0].exercises).toEqual([
      { exerciseId: 'bench', sets: '4', from: '5', to: '6', step: '2,5' },
      { exerciseId: 'plank', sets: '3', from: '60', to: '90', step: '10' },
    ]);
    expect(planDraftService.planOf(draft, kindOf)).toEqual({ name: 'PPL', days: PLAN.days });
  });

  it('starts with one day and proposes the next free weekday', () => {
    const empty = planDraftService.empty();

    expect(empty.days).toEqual([{ name: '', weekday: 'MONDAY', exercises: [] }]);
    expect(planDraftService.withNewDay(empty).days[1].weekday).toBe('WEDNESDAY');
    const full: PlanDraft = {
      name: '',
      days: ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'].map(
        (weekday) => ({
          name: weekday,
          weekday: weekday as PlanDraft['days'][0]['weekday'],
          exercises: [],
        }),
      ),
    };
    expect(planDraftService.withNewDay(full).days).toHaveLength(7);
  });

  it('proposes a target that fits the kind of exercise', () => {
    expect(planDraftService.newExercise('bench', 'WEIGHTED')).toEqual({
      exerciseId: 'bench',
      sets: '3',
      from: '8',
      to: '10',
      step: '2,5',
    });
    expect(planDraftService.newExercise('plank', 'TIMED')).toMatchObject({
      from: '30',
      to: '60',
      step: '10',
    });
  });

  it('accepts a complete plan', () => {
    expect(planDraftService.errorsOf(planDraftService.draftOf(PLAN, kindOf))).toEqual({});
  });

  it('points at the missing names and days', () => {
    expect(planDraftService.errorsOf({ name: ' ', days: [] })).toEqual({
      name: 'sport.validation.planName',
      days: 'sport.validation.planDays',
    });
    const unnamed = planDraftService.errorsOf({
      name: 'A',
      days: [{ name: ' ', weekday: 'MONDAY', exercises: [] }],
    });
    expect(unnamed).toEqual({ dayNames: 'sport.validation.planDayName' });
  });

  it('refuses two days with the same name', () => {
    const twice = planDraftService.errorsOf({
      name: 'A',
      days: [
        { name: 'Push', weekday: 'MONDAY', exercises: [] },
        { name: ' push', weekday: 'FRIDAY', exercises: [] },
      ],
    });

    expect(twice).toEqual({ days: 'sport.validation.planDays' });
  });

  it('refuses a target that does not make sense', () => {
    const withTarget = (sets: string, from: string, to: string, step: string): PlanDraft => ({
      name: 'A',
      days: [
        {
          name: 'Push',
          weekday: 'MONDAY',
          exercises: [{ exerciseId: 'bench', sets, from, to, step }],
        },
      ],
    });

    expect(planDraftService.errorsOf(withTarget('0', '5', '6', '2,5')).targets).toBe(
      'sport.validation.planTarget',
    );
    expect(planDraftService.errorsOf(withTarget('3', '7', '6', '2,5')).targets).toBeDefined();
    expect(planDraftService.errorsOf(withTarget('3', '5', '6', '')).targets).toBeDefined();
    expect(planDraftService.errorsOf(withTarget('21', '5', '6', '1')).targets).toBeDefined();
    expect(planDraftService.errorsOf(withTarget('20', '6', '6', '0')).targets).toBeUndefined();
  });
});
