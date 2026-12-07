import { APIRequestContext, Locator, Page, expect } from '@playwright/test';
import { randomUUID } from 'node:crypto';

const BOOKS_API = 'http://localhost:8090/api/books';

export interface SeedPlacement {
  readonly id: string;
  readonly slot: 'PART' | 'EXTRA_BEFORE_FIRST' | 'EXTRA_AFTER_PART' | 'EXTRA_AT_END' | 'UNNUMBERED';
  readonly part?: number;
}

export interface SeedBook {
  readonly title: string;
  readonly genres?: string[];
  readonly series?: SeedPlacement;
  readonly volume?: readonly [number, number];
  readonly isbn?: string;
  readonly authors?: string[];
  readonly copy?: 'ON_SHELF' | 'WISHLIST';
  readonly rating?: number;
  readonly coverColor?: string;
  readonly description?: string;
  readonly reading?: 'NOT_READ' | 'READING' | 'FINISHED';
  readonly finishedOn?: string;
  readonly pages?: number;
  readonly publisher?: string;
  readonly language?: string;
}

export function uniqueTitle(base: string): string {
  return `${base} ${randomUUID().slice(0, 8)}`;
}

export async function seedBook(request: APIRequestContext, book: SeedBook): Promise<string> {
  const id = randomUUID();
  const response = await request.put(`${BOOKS_API}/${id}`, {
    data: {
      title: book.title,
      authors: book.authors ?? ['Stanisław Lem'],
      details: {
        genres: book.genres ?? ['Powieść'],
        series: book.series,
        rating: book.rating,
        description: book.description,
        coverColor: book.coverColor ?? '#1f9894',
        edition:
          book.volume || book.isbn || book.pages || book.publisher || book.language
            ? {
                isbn: book.isbn,
                publisher: book.publisher,
                language: book.language,
                volumeNumber: book.volume?.[0],
                volumeCount: book.volume?.[1],
                pageCount: book.pages,
              }
            : undefined,
      },
      copy: { status: book.copy ?? 'ON_SHELF' },
      reading: book.finishedOn
        ? { status: 'FINISHED', finishedOn: book.finishedOn }
        : { status: book.reading ?? 'NOT_READ' },
    },
  });
  expect(response.status()).toBe(201);
  return id;
}

export async function seedSeries(
  request: APIRequestContext,
  name: string,
  mainGenres: string[],
): Promise<string> {
  const id = randomUUID();
  const response = await request.put(`${BOOKS_API}/series/${id}`, { data: { name, mainGenres } });
  expect(response.status()).toBe(201);
  return id;
}

export class LibraryPage {
  constructor(readonly page: Page) {}

  async open(): Promise<void> {
    await this.page.goto('/books');
    await expect(this.page.getByTestId('hero')).toBeVisible();
  }

  async search(text: string): Promise<void> {
    await this.page.getByTestId('search').fill(text);
    await expect(this.page.getByTestId('count')).toContainText(text);
  }

  card(title: string): Locator {
    return this.page.getByTestId('book-card').filter({ hasText: title });
  }

  async openBook(title: string): Promise<Locator> {
    await this.search(title);
    await this.showFound(title);
    await this.card(title).click();
    const dialog = this.page.getByTestId('book-dialog');
    await expect(dialog.getByRole('heading', { name: title })).toBeVisible();
    return dialog;
  }

  async showFound(title: string): Promise<void> {
    const seriesStack = this.page.getByTestId('series-stack');
    await expect(this.card(title).or(seriesStack).first()).toBeVisible();
    if (await seriesStack.isVisible()) {
      await seriesStack.click();
      await expect(this.card(title)).toBeVisible();
    }
  }

  confirm(): Locator {
    return this.page.getByTestId('confirm');
  }

  toast(): Locator {
    return this.page.getByTestId('toast');
  }
}
