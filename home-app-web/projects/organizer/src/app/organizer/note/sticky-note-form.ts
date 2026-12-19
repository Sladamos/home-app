import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  afterNextRender,
  computed,
  inject,
  input,
  viewChild,
} from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { OrganizerSavingService } from '../shared/organizer-saving.service';
import { LONGEST_NOTE, NOTE_COLOURS } from './note-models';
import { NoteWritingService, WrittenNote } from './note-writing.service';
import { TiltService } from './tilt.service';

@Component({
  selector: 'app-sticky-note-form',
  imports: [TranslocoDirective],
  template: `
    <form *transloco="let t" novalidate data-testid="note-form" (submit)="save($event)">
      <textarea
        #words
        data-testid="note-text"
        [attr.maxlength]="longest"
        [value]="written().text"
        [attr.placeholder]="t('organizer.note.example')"
        [attr.aria-label]="t('organizer.note.text')"
        (input)="noteWritingService.change({ text: words.value })"
        (keydown.control.enter)="save($event)"
        (keydown.meta.enter)="save($event)"
      ></textarea>
      <div class="colours" role="group" [attr.aria-label]="t('organizer.note.colour')">
        @for (colour of colours; track colour) {
          <button
            type="button"
            [attr.data-colour]="colour"
            [attr.data-testid]="'colour-' + colour"
            [attr.aria-pressed]="colour === written().colour"
            [attr.aria-label]="t('organizer.note.colours.' + colour)"
            [attr.title]="t('organizer.note.colours.' + colour)"
            (click)="noteWritingService.change({ colour })"
          ></button>
        }
      </div>
      <div class="note-foot">
        <button type="submit" data-testid="save" [disabled]="organizerSavingService.saving()">
          {{ written().added ? t('organizer.add') : t('organizer.save') }}
        </button>
        <button type="button" data-testid="cancel" (click)="leave()">{{ t('app.cancel') }}</button>
      </div>
      <i class="tape"></i>
    </form>
  `,
  host: {
    class: 'slip writing',
    '[attr.data-colour]': 'written().colour',
    '[style.--tilt]': 'tilt()',
    '(document:keydown.escape)': 'onEscape($event)',
  },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class StickyNoteForm {
  protected readonly noteWritingService = inject(NoteWritingService);
  protected readonly organizerSavingService = inject(OrganizerSavingService);
  private readonly tiltService = inject(TiltService);
  private readonly words = viewChild.required<ElementRef<HTMLTextAreaElement>>('words');

  readonly written = input.required<WrittenNote>();
  protected readonly colours = NOTE_COLOURS;
  protected readonly longest = LONGEST_NOTE;
  protected readonly tilt = computed(() => this.tiltService.of(this.written().id));

  constructor() {
    afterNextRender(() => {
      const words = this.words().nativeElement;
      words.focus();
      words.setSelectionRange(words.value.length, words.value.length);
    });
  }

  protected save(event: Event): void {
    event.preventDefault();
    this.words().nativeElement.focus();
    this.noteWritingService.save();
  }

  protected leave(): void {
    this.noteWritingService.leave(() => undefined);
  }

  protected onEscape(event: Event): void {
    if (event.defaultPrevented) {
      return;
    }
    event.preventDefault();
    this.leave();
  }
}
