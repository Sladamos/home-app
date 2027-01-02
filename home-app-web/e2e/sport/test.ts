import { APIRequestContext, expect } from '@playwright/test';
import { test as base } from '../test';
import { SportJournal } from './journal';

const API = '/api/sport';
const KINDS = [
  { list: 'trips', trash: 'trip-trash' },
  { list: 'routes', trash: 'route-trash' },
  { list: 'swims', trash: 'swim-trash' },
  { list: 'weights', trash: 'weight-trash' },
  { list: 'blood-pressures', trash: 'blood-pressure-trash' },
  { list: 'workouts', trash: 'workout-trash' },
];

interface Stored {
  readonly id: string;
}

async function removeAll(request: APIRequestContext, list: string): Promise<void> {
  const response = await request.get(`${API}/${list}`);
  const entries: Stored[] = await response.json();
  for (const { id } of entries) {
    const removed = await request.delete(`${API}/${list}/${id}`);
    expect(removed.ok()).toBe(true);
  }
}

async function startOver(request: APIRequestContext) {
  for (const { list, trash } of KINDS) {
    const response = await request.get(`${API}/${list}`);
    const entries: Stored[] = await response.json();
    for (const { id } of entries) {
      const removed = await request.put(`${API}/${trash}/${id}`);
      expect(removed.ok()).toBe(true);
    }
    const emptied = await request.delete(`${API}/${trash}`);
    expect(emptied.ok()).toBe(true);
  }
  await removeAll(request, 'plans');
  await removeAll(request, 'exercises');
  const forgotten = await request.delete(`${API}/chess-account`);
  expect(forgotten.ok()).toBe(true);
  await forgetGames(request);
}

async function forgetGames(request: APIRequestContext) {
  const steam = await request.delete(`${API}/cs-account`);
  expect(steam.ok()).toBe(true);
  const accounts = await request.put(`${API}/lol-accounts`, { data: { accounts: [] } });
  expect(accounts.ok()).toBe(true);
  for (const key of ['STEAM', 'LEETIFY', 'RIOT']) {
    const keyForgotten = await request.delete(`${API}/game-keys/${key}`);
    expect(keyForgotten.ok()).toBe(true);
  }
}

export const test = base.extend<{ journal: SportJournal }>({
  journal: async ({ page, request }, use) => {
    await startOver(request);
    await use(new SportJournal(page));
  },
});

export { expect };
