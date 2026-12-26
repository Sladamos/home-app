import { APIRequestContext, expect } from '@playwright/test';
import { test as base } from '../test';
import { SportJournal } from './journal';

const API = '/api/sport';
const KINDS = [
  { list: 'swims', trash: 'swim-trash' },
  { list: 'weights', trash: 'weight-trash' },
  { list: 'blood-pressures', trash: 'blood-pressure-trash' },
];

interface Stored {
  readonly id: string;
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
}

export const test = base.extend<{ journal: SportJournal }>({
  journal: async ({ page, request }, use) => {
    await startOver(request);
    await use(new SportJournal(page));
  },
});

export { expect };
