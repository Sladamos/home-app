import { ChangeDetectionStrategy, Component, computed, inject, input, signal } from '@angular/core';
import { AppIcon } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { FlatSavingService } from '../shared/flat-saving.service';
import { FlatPlanPicture } from './flat-plan-picture';
import { SMALLEST_ROOM } from './plan-change.service';
import { PlanEditorService } from './plan-editor.service';
import { EMPTY_LAYOUT } from './plan-models';
import { PlanPictureService } from './plan-picture.service';
import { PlanToolService } from './plan-tool.service';
import { READY_LAYOUTS, ReadyLayout, ReadyLayoutService, RoomSize } from './ready-layout.service';

const LARGEST_ROOM = 5000;

/** Three ways to begin a plan: a picture from the advert, sizes of rooms or a ready layout. */
@Component({
  selector: 'app-plan-start',
  imports: [AppIcon, FlatPlanPicture, TranslocoDirective],
  templateUrl: './plan-start.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PlanStart {
  private readonly readyLayoutService = inject(ReadyLayoutService);
  private readonly planEditorService = inject(PlanEditorService);
  private readonly planToolService = inject(PlanToolService);
  private readonly planPictureService = inject(PlanPictureService);
  protected readonly flatSavingService = inject(FlatSavingService);

  readonly flatId = input.required<string>();

  protected readonly rows = signal<readonly RoomSize[]>([
    { name: this.readyLayoutService.nameOf('living'), width: 480, length: 380 },
    { name: this.readyLayoutService.nameOf('kitchen'), width: 260, length: 300 },
    { name: this.readyLayoutService.nameOf('bedroom'), width: 360, length: 320 },
    { name: this.readyLayoutService.nameOf('bathroom'), width: 220, length: 200 },
    { name: this.readyLayoutService.nameOf('hall'), width: 300, length: 160 },
  ]);
  protected readonly layouts = READY_LAYOUTS.map((name) => ({
    name,
    layout: this.readyLayoutService.layoutOf(name),
  }));
  private readonly usable = computed(() =>
    this.rows()
      .map((row) => ({ ...row, name: row.name.trim() }))
      .filter(
        ({ name, width, length }) =>
          name !== '' &&
          [width, length].every((side) => side >= SMALLEST_ROOM && side <= LARGEST_ROOM),
      ),
  );
  protected readonly arrangeable = computed(
    () => this.rows().length > 0 && this.usable().length === this.rows().length,
  );

  protected choosePicture(event: Event): void {
    const field = event.target as HTMLInputElement;
    const file = field.files?.[0];
    field.value = '';
    if (file) {
      void this.planPictureService.trace(this.flatId(), file);
    }
  }

  protected addRow(): void {
    const name = this.readyLayoutService.nameOf('room');
    this.rows.update((rows) => [...rows, { name, width: 300, length: 300 }]);
  }

  protected removeRow(position: number): void {
    this.rows.update((rows) => rows.filter((_, other) => other !== position));
  }

  protected changeRow(position: number, change: Partial<RoomSize>): void {
    this.rows.update((rows) =>
      rows.map((row, other) => (other === position ? { ...row, ...change } : row)),
    );
  }

  protected arrange(): void {
    const rooms = this.readyLayoutService.roomsOf(this.usable());
    this.planToolService.use('rooms');
    this.planEditorService.change({ ...EMPTY_LAYOUT, rooms });
  }

  protected use(name: ReadyLayout): void {
    this.planToolService.use('items');
    this.planEditorService.change(this.readyLayoutService.layoutOf(name));
  }
}
