import { APIRequestContext, expect } from '@playwright/test';
import { test as base } from '../test';
import { Budget } from './budget';

const API = '/api/finance';
const BANK_ID = '00000000-0000-4000-8000-000000000002';
const CASH_ID = '00000000-0000-4000-8000-000000000001';
const LAST_SEEDED_KIND = '00000000-0000-4000-8000-000000000112';

interface Stored {
  readonly id: string;
}

async function removeAll(
  request: APIRequestContext,
  address: string,
  kept: (id: string) => boolean,
) {
  const response = await request.get(`${API}/${address}`);
  const items: Stored[] = await response.json();
  for (const { id } of items.filter((item) => !kept(item.id))) {
    const removed = await request.delete(`${API}/${address}/${id}`);
    expect(removed.ok()).toBe(true);
  }
}

async function startOver(request: APIRequestContext) {
  await removeAll(request, 'operations', () => false);
  await removeAll(request, 'assignments', () => false);
  await removeAll(request, 'recurring-expenses', () => false);
  await removeAll(request, 'recurring-incomes', () => false);
  await removeAll(request, 'expense-templates', () => false);
  await removeAll(request, 'goals', () => false);
  await removeAll(request, 'accounts', (id) => id === BANK_ID || id === CASH_ID);
  await removeAll(request, 'kinds', (id) => id <= LAST_SEEDED_KIND);
  const restored = [
    await request.patch(`${API}/accounts/${BANK_ID}`, { data: { name: 'Konto', archived: false } }),
    await request.put(`${API}/accounts/order`, { data: { accountIds: [BANK_ID, CASH_ID] } }),
    await request.put(`${API}/limits`, { data: {} }),
    await request.put(`${API}/highlighted-kinds`, { data: { mode: 'BIGGEST', kindIds: [] } }),
  ];
  expect(restored.every((response) => response.ok())).toBe(true);
}

export const test = base.extend<{ budget: Budget }>({
  budget: async ({ page, request }, use) => {
    await startOver(request);
    await use(new Budget(page));
  },
});

export { expect };
