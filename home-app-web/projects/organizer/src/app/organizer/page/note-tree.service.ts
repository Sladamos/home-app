import { Injectable, computed, inject, signal } from '@angular/core';
import { NotePage, TOP } from './note-page-models';
import { NotePageWritingService } from './note-page-writing.service';
import { NotePageService } from './note-page.service';

@Injectable({ providedIn: 'root' })
export class NoteTreeService {
  private readonly notePageService = inject(NotePageService);
  private readonly notePageWritingService = inject(NotePageWritingService);
  private readonly folded = signal<ReadonlySet<string>>(new Set());

  readonly pages = computed<readonly NotePage[]>(() => {
    const written = this.notePageWritingService.written();
    return this.notePageService
      .pages()
      .map((page) => (page.id === written?.id ? { ...page, title: written.title } : page));
  });
  readonly pinned = computed(() => this.pages().filter(({ pinned }) => pinned));

  pageOf(id: string): NotePage | undefined {
    return this.pages().find((page) => page.id === id);
  }

  subpagesOf(id: string): readonly NotePage[] {
    return this.pages().filter(({ parentId }) => parentId === id);
  }

  pathOf(id: string): readonly NotePage[] {
    const parent = this.pageOf(this.pageOf(id)?.parentId ?? TOP);
    return parent ? [...this.pathOf(parent.id), parent] : [];
  }

  familyOf(id: string): readonly string[] {
    return [id, ...this.subpagesOf(id).flatMap((page) => this.familyOf(page.id))];
  }

  isFolded(id: string): boolean {
    return this.folded().has(id);
  }

  toggle(id: string): void {
    this.folded.update((folded) => {
      const toggled = new Set(folded);
      if (!toggled.delete(id)) {
        toggled.add(id);
      }
      return toggled;
    });
  }

  reveal(id: string): void {
    const path = this.pathOf(id).map((page) => page.id);
    this.unfold(path);
  }

  unfold(ids: readonly string[]): void {
    this.folded.update((folded) => new Set([...folded].filter((id) => !ids.includes(id))));
  }
}
