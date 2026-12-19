import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { AppIcon } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { NoteActionService } from './note-action.service';
import { StickyNote } from './note-models';
import { NoteTextService } from './note-text.service';
import { NoteWritingService } from './note-writing.service';
import { TiltService } from './tilt.service';

@Component({
  selector: 'app-sticky-note-card',
  imports: [AppIcon, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <button
        type="button"
        class="read"
        data-testid="note-read"
        (click)="noteWritingService.edit(note())"
      >
        <span class="words">{{ note().text }}</span>
      </button>
      <div class="slip-end">
        <span>{{ noteTextService.added(note().addedOn) }}</span>
        <button
          type="button"
          class="settle"
          data-testid="settle"
          [attr.aria-label]="t('organizer.note.settle')"
          (click)="noteActionService.settle(note().id)"
        >
          <span>{{ t('organizer.note.settle') }}</span><app-icon name="check" />
        </button>
      </div>
      <i class="tape"></i>
    </ng-container>
  `,
  host: {
    class: 'slip',
    'data-testid': 'note',
    '[attr.data-colour]': 'note().colour',
    '[style.--tilt]': 'tilt()',
  },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class StickyNoteCard {
  protected readonly noteActionService = inject(NoteActionService);
  protected readonly noteTextService = inject(NoteTextService);
  protected readonly noteWritingService = inject(NoteWritingService);
  private readonly tiltService = inject(TiltService);

  readonly note = input.required<StickyNote>();
  protected readonly tilt = computed(() => this.tiltService.of(this.note().id));
}
