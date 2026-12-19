import { Injectable } from '@angular/core';

export type OutlineDestination = string | readonly unknown[] | null;

export interface OutlineItem {
  readonly title: string;
  readonly dest: OutlineDestination;
  readonly items: readonly OutlineItem[];
}

export interface OutlineSource {
  readonly pageOf: (destination: OutlineDestination) => Promise<number>;
}

export interface ManualChapter {
  readonly title: string;
  readonly level: number;
  readonly page: number;
}

@Injectable({ providedIn: 'root' })
export class ManualContentsService {
  contentsOf(
    outline: readonly OutlineItem[],
    source: OutlineSource,
  ): Promise<readonly ManualChapter[]> {
    return this.chaptersOn(0, outline, source);
  }

  chapterOn(contents: readonly ManualChapter[], page: number): number {
    const pages = contents.map((chapter) => chapter.page);
    return pages.includes(page)
      ? pages.indexOf(page)
      : pages.map((earlier) => earlier < page).lastIndexOf(true);
  }

  private async chaptersOn(
    level: number,
    outline: readonly OutlineItem[],
    source: OutlineSource,
  ): Promise<readonly ManualChapter[]> {
    const chapters = await Promise.all(
      outline.map(async ({ title, dest, items }) => {
        const page = await source.pageOf(dest).catch(() => 0);
        const name = title.trim();
        const own = name && page ? [{ title: name, level, page }] : [];
        return [...own, ...(await this.chaptersOn(level + 1, items, source))];
      }),
    );
    return chapters.flat();
  }
}
