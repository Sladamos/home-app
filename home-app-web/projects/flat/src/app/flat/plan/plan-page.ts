import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  computed,
  effect,
  inject,
  input,
  signal,
  untracked,
} from '@angular/core';
import { Router } from '@angular/router';
import { AppIcon } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { FlatService } from '../data/flat.service';
import { SceneView } from '../scene/scene-view';
import { ChosenFlatService } from '../shared/chosen-flat.service';
import { FurniturePanel } from './furniture-panel';
import { PlanActionService } from './plan-action.service';
import { PlanBoard } from './plan-board';
import { PlanDetails } from './plan-details';
import { PlanEditorService } from './plan-editor.service';
import { PlanStart } from './plan-start';
import { PlanMode, PlanToolService } from './plan-tool.service';
import { RoomsPanel } from './rooms-panel';

const VIEWS = ['PLAN', 'SCENE', 'WALK'] as const;
type PlanView = (typeof VIEWS)[number];
const MODES: readonly PlanMode[] = ['items', 'rooms'];
const NUDGE = 5;
const NUDGES: Readonly<Record<string, { readonly x: number; readonly y: number }>> = {
  ArrowLeft: { x: -NUDGE, y: 0 },
  ArrowRight: { x: NUDGE, y: 0 },
  ArrowUp: { x: 0, y: -NUDGE },
  ArrowDown: { x: 0, y: NUDGE },
};

@Component({
  selector: 'app-plan-page',
  imports: [
    AppIcon,
    FurniturePanel,
    PlanBoard,
    PlanDetails,
    PlanStart,
    RoomsPanel,
    SceneView,
    TranslocoDirective,
  ],
  templateUrl: './plan-page.html',
  host: { '(document:keydown)': 'press($event)' },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PlanPage {
  protected readonly flatService = inject(FlatService);
  protected readonly chosenFlatService = inject(ChosenFlatService);
  protected readonly planEditorService = inject(PlanEditorService);
  protected readonly planToolService = inject(PlanToolService);
  private readonly planActionService = inject(PlanActionService);
  private readonly router = inject(Router);

  readonly id = input<string>();

  protected readonly views = VIEWS;
  protected readonly modes = MODES;
  protected readonly view = signal<PlanView>('PLAN');
  protected readonly fullWalls = signal(false);
  protected readonly layout = this.planEditorService.layout;
  protected readonly empty = computed(() => {
    const { rooms, picture } = this.layout();
    return rooms.length === 0 && !picture;
  });
  protected readonly shownView = computed(() =>
    this.layout().rooms.length === 0 ? 'PLAN' : this.view(),
  );
  private readonly flatId = computed(() => this.chosenFlatService.flat()?.id);

  constructor() {
    effect(() => {
      const id = this.id();
      if (id) {
        this.chosenFlatService.choose(id);
      }
    });
    effect(() => {
      const id = this.flatId();
      untracked(() => this.open(id));
    });
    inject(DestroyRef).onDestroy(() => this.planEditorService.close());
  }

  mayLeave(): Promise<boolean> {
    return this.planEditorService.mayLeave();
  }

  protected show(view: PlanView): void {
    this.planToolService.take(null);
    this.view.set(view);
  }

  protected async change(event: Event): Promise<void> {
    const select = event.target as HTMLSelectElement;
    if (await this.mayLeave()) {
      await this.router.navigate(['/plan', select.value], { replaceUrl: true });
    } else {
      select.value = this.flatId() ?? '';
    }
  }

  protected press(event: KeyboardEvent): void {
    const target = event.target as HTMLElement;
    const elsewhere = target.closest(
      'input, textarea, select, [role="dialog"], [role="alertdialog"]',
    );
    if (event.defaultPrevented || elsewhere || this.empty()) {
      return;
    }
    if (this.use(event)) {
      event.preventDefault();
    }
  }

  private open(id: string | undefined): void {
    this.view.set('PLAN');
    this.planToolService.reset();
    if (id) {
      this.planEditorService.open(id);
    } else {
      this.planEditorService.close();
    }
  }

  private use(event: KeyboardEvent): boolean {
    if (event.ctrlKey || event.metaKey) {
      return this.travel(event);
    }
    if (this.shownView() !== 'PLAN') {
      return false;
    }
    if (event.key === 'Escape') {
      return this.planToolService.putDown();
    }
    if (!this.planToolService.picked()) {
      return false;
    }
    const nudge = NUDGES[event.key];
    if (nudge) {
      this.planActionService.move(nudge);
      return true;
    }
    if (event.code === 'KeyR') {
      this.planActionService.turn();
      return true;
    }
    if (event.key === 'Delete' || event.key === 'Backspace') {
      this.planActionService.remove();
      return true;
    }
    return false;
  }

  private travel({ code, shiftKey }: KeyboardEvent): boolean {
    if (code === 'KeyY' || (code === 'KeyZ' && shiftKey)) {
      this.planEditorService.redo();
      return true;
    }
    if (code === 'KeyZ') {
      this.planEditorService.undo();
      return true;
    }
    return false;
  }
}
