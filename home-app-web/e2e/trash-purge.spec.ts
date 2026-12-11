import { APIRequestContext, expect } from '@playwright/test';
import { randomUUID } from 'node:crypto';
import { resolve } from 'node:path';
import { fileDatabase, startBackend } from './backend.mjs';
import { uniqueTitle } from './library';
import { test } from './test';

const PORT = 8096;
const BOOKS_API = `http://localhost:${PORT}/api/books`;
const STARTS_TAKE_MS = 240_000;

interface Library {
  readonly dataFolder: string;
  readonly clockOffset: string;
}

async function withLibrary(library: Library, work: () => Promise<void>): Promise<void> {
  const database = fileDatabase(library.dataFolder);
  const backend = startBackend({
    port: PORT,
    database,
    dataFolder: library.dataFolder,
    clockOffset: library.clockOffset,
  });
  try {
    await backend.ready();
    await work();
  } finally {
    await backend.stop();
  }
}

async function addBook(request: APIRequestContext, title: string): Promise<string> {
  const id = randomUUID();
  const added = await request.put(`${BOOKS_API}/${id}`, {
    data: {
      title,
      authors: ['Stanisław Lem'],
      details: { genres: ['Powieść'], coverColor: '#1f9894' },
      copy: { status: 'ON_SHELF' },
      reading: { status: 'NOT_READ' },
    },
  });
  expect(added.status()).toBe(201);
  return id;
}

async function trashedTitles(request: APIRequestContext): Promise<string[]> {
  const trash = await request.get(`${BOOKS_API}/trash`);
  expect(trash.ok()).toBe(true);
  const books: { title: string }[] = await trash.json();
  return books.map((book) => book.title);
}

test.describe('trash', () => {
  test('removes a book for good seven days after it went to the trash', async ({ request }) => {
    test.setTimeout(STARTS_TAKE_MS);
    const dataFolder = resolve(`../home-app-books/target/e2e-trash-${randomUUID().slice(0, 8)}`);
    const title = uniqueTitle('Solaris');
    let id = '';

    await withLibrary({ dataFolder, clockOffset: '0s' }, async () => {
      id = await addBook(request, title);
      const trashed = await request.put(`${BOOKS_API}/${id}/trash`);
      expect(trashed.status()).toBe(204);
      expect(await trashedTitles(request)).toEqual([title]);
    });

    await withLibrary({ dataFolder, clockOffset: '6d' }, async () => {
      expect(await trashedTitles(request)).toEqual([title]);
    });

    await withLibrary({ dataFolder, clockOffset: '8d' }, async () => {
      expect(await trashedTitles(request)).toEqual([]);
      const book = await request.get(`${BOOKS_API}/${id}`);
      expect(book.status()).toBe(404);
    });
  });
});
