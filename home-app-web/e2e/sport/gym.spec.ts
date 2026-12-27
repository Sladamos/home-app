import { APIRequestContext, expect as expectResponse } from '@playwright/test';
import { SportJournal } from './journal';
import { expect, test } from './test';

const API = '/api/sport';
const WEEKDAYS = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'];

function todaysWeekday(): string {
  return WEEKDAYS[(new Date().getDay() + 6) % 7];
}

async function put(request: APIRequestContext, address: string, body: object): Promise<string> {
  const id = crypto.randomUUID();
  const response = await request.put(`${API}/${address}/${id}`, { data: body });
  expectResponse(response.ok()).toBe(true);
  return id;
}

async function addExercise(request: APIRequestContext, name: string, kind = 'WEIGHTED') {
  return put(request, 'exercises', { name, kind });
}

async function addPushPlan(request: APIRequestContext, bench: string): Promise<string> {
  const target = { exerciseId: bench, sets: 3, countFrom: 5, countTo: 6, countStep: 1 };
  const day = {
    name: 'Push',
    weekday: todaysWeekday(),
    exercises: [{ ...target, weightStepGrams: 2500 }],
  };
  return put(request, 'plans', { name: 'PPL', days: [day] });
}

async function addWorkout(
  request: APIRequestContext,
  journal: SportJournal,
  workout: { readonly daysAgo: number; readonly exerciseId: string; readonly sets: number[][] },
): Promise<string> {
  const sets = workout.sets.map(([count, weightGrams]) => ({ count, weightGrams }));
  return put(request, 'workouts', {
    day: journal.dayAgo(workout.daysAgo),
    name: 'Push',
    durationSeconds: 3600,
    note: '',
    exercises: [{ exerciseId: workout.exerciseId, sets }],
  });
}

test('a plan made in the form shows its days and what comes next', async ({ page, journal }) => {
  await journal.open('plan');
  await expect(page.getByTestId('plan-empty')).toBeVisible();

  await page.getByTestId('add-plan').click();
  await page.getByTestId('plan-name').fill('PPL');
  await page.getByTestId('plan-day-name').fill('Push');
  await page.getByTestId('plan-weekday').selectOption(todaysWeekday());
  await page.getByTestId('exercise-pick').selectOption('new');
  await page.getByTestId('new-exercise-name').fill('Wyciskanie leżąc');
  await page.getByTestId('new-exercise-add').click();
  await expect(page.getByTestId('plan-exercise')).toContainText('Wyciskanie leżąc');
  await page.getByTestId('target-sets').fill('4');
  await page.getByTestId('target-from').fill('5');
  await page.getByTestId('target-to').fill('6');
  await page.getByTestId('save').click();
  await journal.noDialog();

  await expect(page.getByTestId('toast')).toContainText('Dodano plan');
  const day = page.getByTestId('plan-day-card');
  await expect(day).toContainText('Push');
  await expect(day.getByTestId('plan-row')).toContainText('Wyciskanie leżąc');
  await expect(day.getByTestId('plan-row')).toContainText('4 × 5–6');
  await expect(page.getByTestId('plan-this-week')).toContainText('0 z 1');
  await expect(page.getByTestId('plan-next')).toContainText('Push');
  await expect(page.getByTestId('start-next')).toContainText('Zacznij: Push');
  await expect(page.getByTestId('open-plan')).toContainText('1');
  await expect(page.getByTestId('open-exercises')).toContainText('1');
});

test('a plan needs a name, a named day and sensible targets', async ({ page, journal }) => {
  await journal.open('plan');
  await page.getByTestId('add-plan').click();
  await page.getByTestId('exercise-pick').selectOption('new');
  await page.getByTestId('new-exercise-name').fill('Przysiad');
  await page.getByTestId('new-exercise-add').click();
  await page.getByTestId('target-from').fill('9');
  await page.getByTestId('target-to').fill('6');
  await page.getByTestId('save').click();

  const form = page.getByTestId('plan-form');
  await expect(form).toContainText('Podaj nazwę planu');
  await expect(form).toContainText('Każdy dzień potrzebuje nazwy');
  await expect(form).toContainText('Sprawdź serie i powtórzenia');
  await expect(page.getByTestId('target-to')).toHaveAttribute('aria-invalid', 'true');
});

test('starting the next plan day fills the sets with more weight', async ({
  page,
  journal,
  request,
}) => {
  const bench = await addExercise(request, 'Wyciskanie leżąc');
  await addPushPlan(request, bench);
  await addWorkout(request, journal, {
    daysAgo: 7,
    exerciseId: bench,
    sets: [
      [6, 70000],
      [6, 70000],
      [6, 70000],
    ],
  });
  await journal.open('plan');

  const row = page.getByTestId('plan-row');
  await expect(row).toContainText('6 × 70, 6 × 70, 6 × 70');
  await expect(row.getByTestId('next-time')).toContainText('72,5 kg');
  await expect(row.getByTestId('go-up')).toContainText('+2,5 kg');
  await expect(page.getByTestId('plan-ups')).toContainText('1');

  await page.getByTestId('start-next').click();
  await expect(page.getByTestId('workout-name')).toHaveValue('Push');
  await expect(page.getByTestId('workout-set')).toHaveCount(3);
  await expect(page.getByTestId('set-weight').first()).toHaveValue('72,5');
  await expect(page.getByTestId('set-count').first()).toHaveValue('5');
  await expect(page.getByTestId('new-record')).toBeVisible();
  await page.getByTestId('save').click();
  await journal.noDialog();

  await expect(page.getByTestId('toast')).toContainText('Dodano trening');
  await expect(page.getByTestId('day-done')).toBeVisible();
  await expect(page.getByTestId('plan-this-week')).toContainText('1 z 1');
  await expect(page.getByTestId('start-next')).toContainText('Zacznij: Push');
});

test('a workout counts its volume and remembers the last time', async ({
  page,
  journal,
  request,
}) => {
  const bench = await addExercise(request, 'Wyciskanie leżąc');
  await addWorkout(request, journal, { daysAgo: 3, exerciseId: bench, sets: [[5, 60000]] });
  await journal.open('workouts');

  await page.getByTestId('add-workout').click();
  await page.getByTestId('save').click();
  await expect(page.getByTestId('workout-form')).toContainText('Podaj nazwę treningu');
  await expect(page.getByTestId('workout-form')).toContainText('Dodaj choć jedno ćwiczenie');
  await page.getByTestId('workout-name').fill('Push');
  await page.getByTestId('exercise-pick').selectOption({ label: 'Wyciskanie leżąc' });
  const exercise = page.getByTestId('workout-exercise');
  await expect(exercise).toContainText('ostatnio 5 × 60');
  await page.getByTestId('add-set').click();
  await expect(page.getByTestId('workout-set')).toHaveCount(2);
  await page.getByTestId('set-weight').nth(1).fill('70');
  await page.getByTestId('set-count').nth(1).fill('8');
  await expect(page.getByTestId('workout-live')).toContainText('860 kg');
  await expect(page.getByTestId('new-record')).toBeVisible();
  await page.getByTestId('remove-set').first().click();
  await expect(page.getByTestId('workout-live')).toContainText('560 kg');
  await page.getByTestId('workout-minutes').fill('');
  await page.getByTestId('save').click();
  await journal.noDialog();

  const row = journal.row('workout', 'Push').filter({ hasText: '560 kg' });
  await expect(row).toContainText('Wyciskanie leżąc');
  await expect(row).toContainText('—');
  await expect(page.getByTestId('open-workouts')).toContainText('2');
  await expect(page.getByTestId('by-name')).toContainText('2 razy');
});

test('repeating a workout copies its sets for today', async ({ page, journal, request }) => {
  const bench = await addExercise(request, 'Wyciskanie leżąc');
  await addWorkout(request, journal, { daysAgo: 4, exerciseId: bench, sets: [[5, 65000]] });
  await journal.open('workouts');

  await page.getByTestId('repeat').click();

  await expect(page.getByTestId('workout-name')).toHaveValue('Push');
  await expect(page.getByTestId('set-weight')).toHaveValue('65');
  await page.getByTestId('save').click();
  await journal.noDialog();
  await expect(page.getByTestId('workout-row')).toHaveCount(2);
});

test('a workout goes to the trash and comes back', async ({ page, journal, request }) => {
  const bench = await addExercise(request, 'Wyciskanie leżąc');
  await addWorkout(request, journal, { daysAgo: 1, exerciseId: bench, sets: [[5, 60000]] });
  await journal.open('workouts');

  await journal.row('workout', 'Push').getByRole('button').click();
  await page.getByTestId('move-to-trash').click();
  await journal.noDialog();
  await expect(page.getByTestId('workouts-empty')).toBeVisible();

  await page.getByTestId('open-trash').click();
  const trashed = page.getByTestId('trashed-workout');
  await expect(trashed).toContainText('Trening: Push');
  await trashed.getByTestId('restore').click();
  await expect(page.getByTestId('trash-empty')).toBeVisible();
  await page.getByTestId('open-workouts').click();
  await expect(page.getByTestId('workout-row')).toHaveCount(1);
});

test('leaving a changed workout asks first', async ({ page, journal }) => {
  await journal.open('workouts');
  await page.getByTestId('add-workout').click();
  await page.getByTestId('workout-name').fill('Pull');
  const question = page.getByRole('alertdialog');

  await page.keyboard.press('Escape');
  await expect(question).toContainText('Porzucić zmiany?');
  await question.getByRole('button', { name: 'Wróć do edycji' }).click();
  await expect(page.getByTestId('workout-name')).toHaveValue('Pull');

  await page.getByTestId('cancel').click();
  await question.getByRole('button', { name: 'Porzuć zmiany' }).click();
  await journal.noDialog();
});

test('exercises show their records and only an unused one can go', async ({
  page,
  journal,
  request,
}) => {
  const bench = await addExercise(request, 'Wyciskanie leżąc');
  await addExercise(request, 'Plank', 'TIMED');
  await addWorkout(request, journal, {
    daysAgo: 2,
    exerciseId: bench,
    sets: [
      [8, 70000],
      [3, 80000],
    ],
  });
  await journal.open('exercises');

  const benchRow = journal.row('exercise', 'Wyciskanie leżąc');
  await expect(benchRow.getByTestId('record-best')).toContainText('8 × 70');
  await expect(benchRow.getByTestId('record-estimate')).toContainText('88,7 kg');
  await expect(benchRow).toContainText('80 kg');
  await expect(page.getByTestId('exercise-chip')).toHaveCount(1);

  await benchRow.getByRole('button').click();
  await page.getByTestId('exercise-name').fill('Wyciskanie sztangi');
  await page.getByTestId('save').click();
  await journal.noDialog();
  await expect(journal.row('exercise', 'Wyciskanie sztangi')).toHaveCount(1);

  await journal.row('exercise', 'Wyciskanie sztangi').getByRole('button').click();
  await page.getByTestId('remove-exercise').click();
  await expect(page.getByTestId('toast')).toContainText('Tego ćwiczenia używa plan albo trening');
  await page.getByTestId('cancel').click();

  await journal.row('exercise', 'Plank').getByRole('button').click();
  await page.getByTestId('remove-exercise').click();
  await journal.noDialog();
  await expect(journal.row('exercise', 'Plank')).toHaveCount(0);
});
