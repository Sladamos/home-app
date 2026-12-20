import { CdkMenu, CdkMenuItem, CdkMenuTrigger } from '@angular/cdk/menu';
import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  computed,
  effect,
  inject,
  input,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { AppIcon } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { OrganizerSavingService } from '../shared/organizer-saving.service';
import { PictureViewer } from '../shared/picture-viewer';
import { NoteEditor } from './editor/note-editor';
import { NoteExportForm } from './export/note-export-form';
import { NoteExportService } from './export/note-export.service';
import { NoteGuide } from './note-guide';
import { NoteIcon } from './note-icon';
import { NoteMoveForm } from './note-move-form';
import { NotePageActionService } from './note-page-action.service';
import { LONGEST_PAGE_TITLE, NotePage } from './note-page-models';
import { NotePageWritingService } from './note-page-writing.service';
import { NotePictureService } from './note-picture.service';
import { NoteTreeService } from './note-tree.service';

@Component({
  selector: 'app-note-page-view',
  imports: [
    AppIcon,
    NoteIcon,
    CdkMenu,
    CdkMenuItem,
    CdkMenuTrigger,
    NoteEditor,
    NoteExportForm,
    NoteGuide,
    NoteMoveForm,
    PictureViewer,
    TranslocoDirective,
  ],
  templateUrl: './note-page-view.html',
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class NotePageView {
  protected readonly noteTreeService = inject(NoteTreeService);
  protected readonly notePageWritingService = inject(NotePageWritingService);
  protected readonly notePageActionService = inject(NotePageActionService);
  protected readonly organizerSavingService = inject(OrganizerSavingService);
  protected readonly noteExportService = inject(NoteExportService);
  private readonly notePictureService = inject(NotePictureService);

  readonly page = input.required<NotePage>();
  readonly treeShown = input.required<boolean>();
  readonly treeToggled = output();

  protected readonly longestTitle = LONGEST_PAGE_TITLE;
  protected readonly moving = signal(false);
  protected readonly exportAsked = signal(false);
  protected readonly guideShown = signal(false);
  protected readonly enlarged = signal('');
  protected readonly starts = computed(() => {
    const start = this.notePageWritingService.start();
    return start ? [start] : [];
  });
  protected readonly title = computed(() => this.notePageWritingService.written()?.title ?? '');
  protected readonly unsaved = computed(() =>
    ['retrying', 'refused'].includes(this.notePageWritingService.state()),
  );
  private readonly titleField = viewChild<ElementRef<HTMLTextAreaElement>>('titleField');
  private readonly noteEditor = viewChild(NoteEditor);

  constructor() {
    effect(() => {
      const field = this.titleField()?.nativeElement;
      if (field && !field.value) {
        field.focus();
      }
    });
  }

  protected rename(field: HTMLTextAreaElement): void {
    const title = field.value.replace(/\s*\n\s*/g, ' ');
    if (title !== field.value) {
      field.value = title;
    }
    this.notePageWritingService.change({ title });
  }

  protected goToText(event: Event): void {
    event.preventDefault();
    this.noteEditor()?.focusStart();
  }

  protected goDown(event: Event, { selectionStart, value }: HTMLTextAreaElement): void {
    if (selectionStart === value.length) {
      this.goToText(event);
    }
  }

  protected pictureUrl(id: string): string {
    return this.notePictureService.urlOf(id);
  }
}
