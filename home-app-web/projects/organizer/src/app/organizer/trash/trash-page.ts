import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { AppIcon, ConfirmService, LocalFormatService, ToastService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { concat } from 'rxjs';
import { ChecklistActionService } from '../checklist/checklist-action.service';
import { ChecklistService } from '../checklist/checklist.service';
import { TrashedTask } from '../data/organizer-models';
import { OrganizerService } from '../data/organizer.service';
import { CalendarDayService } from '../dates/calendar-day.service';
import { TodayService } from '../dates/today.service';
import { TaskActionService } from '../dialog/task-action.service';
import { EquipmentActionService } from '../equipment/equipment-action.service';
import { EquipmentService } from '../equipment/equipment.service';
import { NoteActionService } from '../note/note-action.service';
import { NoteColour } from '../note/note-models';
import { StickyNoteService } from '../note/sticky-note.service';
import { NotePageActionService } from '../page/note-page-action.service';
import { NotePageService } from '../page/note-page.service';
import { OrganizerSavingService } from '../shared/organizer-saving.service';
import { WarrantyActionService } from '../warranty/warranty-action.service';
import { WarrantyService } from '../warranty/warranty.service';

interface TrashedThing extends TrashedTask {
  readonly kind: 'task' | 'warranty' | 'equipment' | 'note' | 'page' | 'checklist';
  readonly colour: NoteColour | null;
}

@Component({
  selector: 'app-trash-page',
  imports: [AppIcon, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <div class="page-top">
        <h2>{{ t('organizer.side.trash') }}</h2>
        @if (trashed().length) {
          <button
            type="button"
            class="btn danger"
            data-testid="empty-trash"
            [disabled]="organizerSavingService.saving()"
            (click)="askToEmpty()"
          >
            <app-icon name="trash" />{{ t('organizer.trash.emptyIt') }}
          </button>
        }
      </div>
      <div class="rows">
        @for (thing of trashed(); track thing.id) {
          <div class="row-card" [attr.data-testid]="'trashed-' + thing.kind">
            @if (thing.colour) {
              <span class="scrap" [attr.data-colour]="thing.colour"></span>
            }
            <span class="open">
              @switch (thing.kind) {
                @case ('warranty') {
                  <b>{{ t('organizer.warranty.named', { name: thing.title }) }}</b>
                }
                @case ('equipment') {
                  <b>{{ t('organizer.equipment.named', { name: thing.title }) }}</b>
                }
                @case ('page') {
                  <b>{{ t('organizer.page.named', { name: thing.title }) }}</b>
                }
                @case ('checklist') {
                  <b>{{ t('organizer.checklist.named', { name: thing.title }) }}</b>
                }
                @default {
                  <b>{{ thing.title }}</b>
                }
              }
              <span class="meta">{{ t(leftKey(thing), { count: daysLeft(thing) }) }}</span>
            </span>
            <span class="actions">
              <button
                type="button"
                class="btn small"
                data-testid="restore"
                [disabled]="organizerSavingService.saving()"
                (click)="restore(thing)"
              >
                {{ t('organizer.trash.restore') }}
              </button>
            </span>
          </div>
        } @empty {
          <div class="empty" data-testid="trash-empty">{{ t('organizer.trash.empty') }}</div>
        }
      </div>
    </ng-container>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class TrashPage {
  private readonly organizerService = inject(OrganizerService);
  private readonly warrantyService = inject(WarrantyService);
  private readonly warrantyActionService = inject(WarrantyActionService);
  private readonly equipmentService = inject(EquipmentService);
  private readonly equipmentActionService = inject(EquipmentActionService);
  private readonly stickyNoteService = inject(StickyNoteService);
  private readonly noteActionService = inject(NoteActionService);
  private readonly notePageService = inject(NotePageService);
  private readonly notePageActionService = inject(NotePageActionService);
  private readonly checklistService = inject(ChecklistService);
  private readonly checklistActionService = inject(ChecklistActionService);
  private readonly taskActionService = inject(TaskActionService);
  protected readonly organizerSavingService = inject(OrganizerSavingService);
  private readonly calendarDayService = inject(CalendarDayService);
  private readonly todayService = inject(TodayService);
  private readonly localFormatService = inject(LocalFormatService);
  private readonly confirmService = inject(ConfirmService);
  private readonly toastService = inject(ToastService);

  protected readonly trashed = computed<readonly TrashedThing[]>(() => {
    const tasks = this.organizerService
      .trash()
      .map((task) => ({ ...task, kind: 'task' as const, colour: null }));
    const warranties = this.warrantyService.trash().map(({ name, ...warranty }) => ({
      ...warranty,
      title: name,
      kind: 'warranty' as const,
      colour: null,
    }));
    const equipment = this.equipmentService.trash().map(({ name, ...thing }) => ({
      ...thing,
      title: name,
      kind: 'equipment' as const,
      colour: null,
    }));
    const notes = this.stickyNoteService.trash().map(({ text, ...note }) => ({
      ...note,
      title: text,
      kind: 'note' as const,
    }));
    const pages = this.notePageService.trash().map(({ subpages, ...page }) => ({
      ...page,
      title: this.titleOfPage(page.title, subpages),
      kind: 'page' as const,
      colour: null,
    }));
    const checklists = this.checklistService.trash().map(({ name, ...list }) => ({
      ...list,
      title: name,
      kind: 'checklist' as const,
      colour: null,
    }));
    const things = [...tasks, ...warranties, ...equipment, ...notes, ...pages, ...checklists];
    return things.sort((first, second) => second.trashedOn.localeCompare(first.trashedOn));
  });

  protected restore({ id, title, kind }: TrashedThing): void {
    switch (kind) {
      case 'task':
        this.taskActionService.restore(id, title);
        break;
      case 'warranty':
        this.warrantyActionService.restore(id, title);
        break;
      case 'equipment':
        this.equipmentActionService.restore(id, title);
        break;
      case 'note':
        this.noteActionService.restore(id);
        break;
      case 'checklist':
        this.checklistActionService.restore(id, title);
        break;
      case 'page':
        this.notePageActionService.restore(id, this.notePageService.trashedTitleOf(id));
        break;
    }
  }

  protected daysLeft({ purgedOn }: TrashedThing): number {
    const days = this.calendarDayService.daysBetween(this.todayService.today(), purgedOn);
    return Math.max(days, 0);
  }

  protected leftKey(thing: TrashedThing): string {
    return this.localFormatService.pluralKey('organizer.trash.left', this.daysLeft(thing));
  }

  protected askToEmpty(): void {
    this.confirmService.ask({
      titleKey: 'organizer.trash.confirm.title',
      textKey: 'organizer.trash.confirm.text',
      cancelKey: 'app.cancel',
      confirmKey: 'organizer.trash.confirm.ok',
      danger: true,
      onConfirm: () => this.empty(),
    });
  }

  private titleOfPage(title: string, subpages: number): string {
    const name = this.notePageActionService.titleOf({ title });
    return subpages ? `${name} + ${this.notePageActionService.countOfSubpages(subpages)}` : name;
  }

  private empty(): void {
    const emptying = concat(
      this.warrantyService.emptyTrash(),
      this.equipmentService.emptyTrash(),
      this.stickyNoteService.emptyTrash(),
      this.checklistService.emptyTrash(),
      this.notePageService.emptyTrash(),
      this.organizerService.emptyTrash(),
    );
    this.organizerSavingService.save(emptying, () =>
      this.toastService.show({ messageKey: 'organizer.toast.trashEmptied' }),
    );
  }
}
