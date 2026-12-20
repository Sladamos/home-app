import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  inject,
  input,
  signal,
} from '@angular/core';
import { AppIcon } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { OrganizerDialogService } from '../dialog/organizer-dialog.service';
import { ChecklistActionService } from './checklist-action.service';
import { Checklist } from './checklist-models';

@Component({
  selector: 'app-checklist-menu',
  imports: [AppIcon, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <button
        type="button"
        class="icon-btn"
        data-testid="checklist-menu"
        [attr.aria-expanded]="open()"
        [attr.title]="t('organizer.checklist.more')"
        [attr.aria-label]="t('organizer.checklist.moreOf', { name: list().name })"
        (click)="open.set(!open())"
      >
        <app-icon name="dots" />
      </button>
      @if (open()) {
        <div class="checklist-actions">
          <button
            type="button"
            data-testid="edit-checklist"
            (click)="organizerDialogService.editChecklist(list().id)"
          >
            <app-icon name="edit" />{{ t('organizer.edit') }}
          </button>
          @if (list().kind === 'REUSABLE') {
            <button
              type="button"
              data-testid="make-one-time"
              (click)="checklistActionService.makeOneTime(list())"
            >
              <app-icon name="copy" />{{ t('organizer.checklist.makeOneTime') }}
            </button>
          } @else {
            <button
              type="button"
              data-testid="archive-checklist"
              (click)="checklistActionService.archive(list())"
            >
              <app-icon name="archive" />{{ t('organizer.checklist.archive') }}
            </button>
          }
          <button
            type="button"
            class="dangerous"
            data-testid="remove-checklist"
            (click)="checklistActionService.moveToTrash(list())"
          >
            <app-icon name="trash" />{{ t('organizer.remove') }}
          </button>
        </div>
      }
    </ng-container>
  `,
  host: {
    '(document:click)': 'closeUnlessMine($event)',
    '(keydown.escape)': 'close($event)',
  },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ChecklistMenu {
  protected readonly checklistActionService = inject(ChecklistActionService);
  protected readonly organizerDialogService = inject(OrganizerDialogService);
  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef);

  readonly list = input.required<Checklist>();
  protected readonly open = signal(false);

  protected closeUnlessMine({ target }: Event): void {
    const toggle = this.host.nativeElement.querySelector('.icon-btn');
    if (!toggle?.contains(target as Node)) {
      this.open.set(false);
    }
  }

  protected close(event: Event): void {
    if (this.open()) {
      event.preventDefault();
      this.open.set(false);
    }
  }
}
