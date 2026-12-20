import { Injectable, computed, inject, signal } from '@angular/core';
import { ToastService } from '@home-app/shell';
import { TranslocoService } from '@jsverse/transloco';
import { firstValueFrom } from 'rxjs';
import { messageKeyOf } from '../../shared/problem-message';
import { NotePageActionService } from '../note-page-action.service';
import { NotePageApiService } from '../note-page-api.service';
import { NotePageText, TOP } from '../note-page-models';
import { NotePageWritingService } from '../note-page-writing.service';
import { NoteTreeService } from '../note-tree.service';
import { NotePaperService } from './note-paper.service';

export const EXPORT_SCOPES = ['PAGE', 'FAMILY', 'ALL'] as const;
export type ExportScope = (typeof EXPORT_SCOPES)[number];

@Injectable({ providedIn: 'root' })
export class NoteExportService {
  private readonly notePageApiService = inject(NotePageApiService);
  private readonly notePageActionService = inject(NotePageActionService);
  private readonly notePageWritingService = inject(NotePageWritingService);
  private readonly noteTreeService = inject(NoteTreeService);
  private readonly notePaperService = inject(NotePaperService);
  private readonly translocoService = inject(TranslocoService);
  private readonly toastService = inject(ToastService);
  private readonly running = signal(false);

  readonly exporting = computed(() => this.running());

  scopesOf(id: string): readonly ExportScope[] {
    const alone = this.noteTreeService.familyOf(id).length === 1;
    return EXPORT_SCOPES.filter((scope) => scope !== 'FAMILY' || !alone);
  }

  pagesOf(scope: ExportScope, id: string): readonly string[] {
    switch (scope) {
      case 'PAGE':
        return [id];
      case 'FAMILY':
        return this.noteTreeService.familyOf(id);
      case 'ALL':
        return this.noteTreeService
          .subpagesOf(TOP)
          .flatMap((page) => this.noteTreeService.familyOf(page.id));
    }
  }

  async export(scope: ExportScope, id: string): Promise<void> {
    this.running.set(true);
    try {
      const ids = this.pagesOf(scope, id);
      const pages = await Promise.all(ids.map((pageId) => this.read(pageId)));
      const name = scope === 'ALL' ? this.nameOfAll() : pages[0].title;
      await this.notePaperService.print(name, pages);
    } catch (problem) {
      this.toastService.show({ messageKey: messageKeyOf(problem) });
    } finally {
      this.running.set(false);
    }
  }

  private async read(id: string): Promise<NotePageText> {
    const written = this.notePageWritingService.written();
    const reading = this.notePageApiService.content(id);
    const page = written?.id === id ? written : await firstValueFrom(reading);
    return { title: this.notePageActionService.titleOf(page), document: page.document };
  }

  private nameOfAll(): string {
    return this.translocoService.translate('organizer.side.notePages');
  }
}
