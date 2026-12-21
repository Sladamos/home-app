import { APIRequestContext, expect } from '@playwright/test';
import { test as base } from '../test';
import { API, Flats } from './flats';

interface Stored {
  readonly id: string;
}

interface StoredRequirement {
  readonly criterion: string;
  readonly limit?: number;
}

const FIRST_LIMITS: Readonly<Record<string, number>> = { COST: 3400, COMMUTE: 30, SIZE: 45 };
const FIRST_PURCHASE = {
  price: 600_000,
  contribution: 120_000,
  saved: 0,
  monthlySaving: 3000,
  interest: 7,
  years: 25,
  extraCosts: 6,
  doneSteps: [],
};

async function startOver(request: APIRequestContext) {
  const kept = await request.get(`${API}/flats`);
  const flats: Stored[] = await kept.json();
  for (const { id } of flats) {
    const removed = await request.put(`${API}/trash/${id}`);
    expect(removed.ok()).toBe(true);
  }
  const emptied = await request.delete(`${API}/trash`);
  expect(emptied.ok()).toBe(true);
  const owned = await request.get(`${API}/own-furniture`);
  const furniture: Stored[] = await owned.json();
  for (const { id } of furniture) {
    const removed = await request.delete(`${API}/own-furniture/${id}`);
    expect(removed.ok()).toBe(true);
  }
  const wanted = await request.get(`${API}/requirements`);
  const requirements: StoredRequirement[] = await wanted.json();
  for (const { criterion, limit } of requirements) {
    const restored = await request.put(`${API}/requirements/${criterion}`, {
      data: { weight: 3, required: false, limit: limit && FIRST_LIMITS[criterion] },
    });
    expect(restored.ok(), await restored.text()).toBe(true);
  }
  const purchase = await request.put(`${API}/purchase`, { data: FIRST_PURCHASE });
  expect(purchase.ok(), await purchase.text()).toBe(true);
}

export const test = base.extend<{ flats: Flats }>({
  flats: async ({ page, request }, use) => {
    await startOver(request);
    await use(new Flats(page, request));
  },
});

export { expect };
