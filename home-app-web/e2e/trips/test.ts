import { APIRequestContext, expect } from '@playwright/test';
import { test as base } from '../test';
import { TripsPlanner } from './planner';

const API = '/api/trips';

interface Stored {
  readonly id: string;
}

async function startOver(request: APIRequestContext) {
  const response = await request.get(`${API}/trips`);
  const trips: Stored[] = await response.json();
  for (const { id } of trips) {
    const trashed = await request.put(`${API}/trash/TRIP/${id}`);
    expect(trashed.ok()).toBe(true);
  }
  const emptied = await request.delete(`${API}/trash`);
  expect(emptied.ok()).toBe(true);
}

export const test = base.extend<{ planner: TripsPlanner }>({
  planner: async ({ page, request }, use) => {
    await startOver(request);
    await use(new TripsPlanner(page, request));
  },
});

export { expect };
