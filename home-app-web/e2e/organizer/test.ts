import { APIRequestContext, expect } from '@playwright/test';
import { test as base } from '../test';
import { Agenda } from './agenda';
import { Notebook } from './notebook';

const API = '/api/organizer';

interface Stored {
  readonly id: string;
}

async function startOver(request: APIRequestContext) {
  const response = await request.get(`${API}/tasks`);
  const tasks: Stored[] = await response.json();
  for (const { id } of tasks) {
    const removed = await request.put(`${API}/trash/${id}`);
    expect(removed.ok()).toBe(true);
  }
  const kept = await request.get(`${API}/warranties`);
  const warranties: Stored[] = await kept.json();
  for (const { id } of warranties) {
    const removed = await request.put(`${API}/warranty-trash/${id}`);
    expect(removed.ok()).toBe(true);
  }
  const owned = await request.get(`${API}/equipment`);
  const equipment: Stored[] = await owned.json();
  for (const { id } of equipment) {
    const removed = await request.put(`${API}/equipment-trash/${id}`);
    expect(removed.ok()).toBe(true);
  }
  const scrapped = await request.delete(`${API}/equipment-trash`);
  expect(scrapped.ok()).toBe(true);
  const written = await request.get(`${API}/sticky-notes`);
  const notes: Stored[] = await written.json();
  for (const { id } of notes) {
    const removed = await request.put(`${API}/sticky-note-trash/${id}`);
    expect(removed.ok()).toBe(true);
  }
  const thrownAway = await request.delete(`${API}/sticky-note-trash`);
  expect(thrownAway.ok()).toBe(true);
  const checked = await request.get(`${API}/checklists`);
  const checklists: Stored[] = await checked.json();
  for (const { id } of checklists) {
    const removed = await request.put(`${API}/checklist-trash/${id}`);
    expect(removed.ok()).toBe(true);
  }
  const dropped = await request.delete(`${API}/checklist-trash`);
  expect(dropped.ok()).toBe(true);
  const pages = await request.get(`${API}/note-pages`);
  const notePages: Stored[] = await pages.json();
  for (const { id } of notePages) {
    const removed = await request.put(`${API}/note-page-trash/${id}`);
    expect(removed.ok()).toBe(true);
  }
  const torn = await request.delete(`${API}/note-page-trash`);
  expect(torn.ok()).toBe(true);
  const forgotten = await request.delete(`${API}/warranty-trash`);
  expect(forgotten.ok()).toBe(true);
  const emptied = await request.delete(`${API}/trash`);
  const waiting = await request.get(`${API}/phone-tasks`);
  const sentences: Stored[] = await waiting.json();
  for (const { id } of sentences) {
    const removed = await request.delete(`${API}/phone-tasks/${id}`);
    expect(removed.ok()).toBe(true);
  }
  const quietHours = { on: true, from: '22:00', to: '08:00' };
  const settings = { reminderHour: '08:00', desktopNotices: true, quietHours };
  const restored = await request.put(`${API}/settings`, { data: settings });
  expect(emptied.ok() && restored.ok()).toBe(true);
}

export const test = base.extend<{ agenda: Agenda; notebook: Notebook }>({
  agenda: async ({ page, request }, use) => {
    await startOver(request);
    await use(new Agenda(page));
  },
  notebook: async ({ page, agenda }, use) => {
    expect(agenda).toBeDefined();
    await use(new Notebook(page));
  },
});

export { expect };
