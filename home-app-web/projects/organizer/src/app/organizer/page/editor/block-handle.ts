import { CdkMenu, CdkMenuItem, CdkMenuTrigger } from '@angular/cdk/menu';
import {
  ChangeDetectionStrategy,
  Component,
  computed,
  input,
  signal,
  viewChild,
} from '@angular/core';
import { AppIcon } from '@home-app/shell';
import { NoteIcon } from '../note-icon';
import { TranslocoDirective } from '@jsverse/transloco';
import { Editor } from '@tiptap/core';
import { NodeSelection } from '@tiptap/pm/state';

const ROOM_ON_THE_LEFT = 80;
const ROOM_ON_THE_RIGHT = 20;
const HANDLE_WIDTH = 66;
const HANDLE_HEIGHT = 30;
const BETWEEN_BLOCKS = 5;
const TEXT_LINE = 28;

interface HeldBlock {
  readonly position: number;
  readonly left: number;
  readonly top: number;
}

@Component({
  selector: 'app-block-handle',
  imports: [AppIcon, NoteIcon, CdkMenu, CdkMenuItem, CdkMenuTrigger, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      @if (held(); as held) {
        <div
          class="block-handle"
          data-testid="block-handle"
          [style.left.px]="held.left"
          [style.top.px]="held.top"
        >
          <button
            type="button"
            tabindex="-1"
            data-testid="add-block"
            [attr.aria-label]="t('organizer.page.addBlock')"
            [attr.title]="t('organizer.page.addBlock')"
            (click)="addUnder(held.position)"
          >
            <app-icon name="plus" />
          </button>
          <button
            type="button"
            class="grip"
            tabindex="-1"
            draggable="true"
            data-testid="block-grip"
            [cdkMenuTriggerFor]="actions"
            [attr.aria-label]="t('organizer.page.blockActions')"
            [attr.title]="t('organizer.page.blockActions')"
            (dragstart)="drag($event, held.position)"
            (dragend)="drop()"
          >
            <app-note-icon name="grip" />
          </button>
        </div>
      }
      <ng-template #actions>
        <div class="float menu" cdkMenu>
          @if (index() > 0) {
            <button
              type="button"
              cdkMenuItem
              data-testid="block-up"
              (cdkMenuItemTriggered)="move(-1)"
            >
              <app-icon name="up" />{{ t('organizer.page.blockAction.up') }}
            </button>
          }
          @if (index() < count() - 1) {
            <button
              type="button"
              cdkMenuItem
              data-testid="block-down"
              (cdkMenuItemTriggered)="move(1)"
            >
              <app-note-icon name="arrowDown" />{{ t('organizer.page.blockAction.down') }}
            </button>
          }
          <button
            type="button"
            cdkMenuItem
            data-testid="block-copy"
            (cdkMenuItemTriggered)="repeat()"
          >
            <app-icon name="copy" />{{ t('organizer.page.blockAction.copy') }}
          </button>
          <button
            type="button"
            class="bad"
            cdkMenuItem
            data-testid="block-remove"
            (cdkMenuItemTriggered)="remove()"
          >
            <app-icon name="trash" />{{ t('organizer.remove') }}
          </button>
        </div>
      </ng-template>
    </ng-container>
  `,
  host: {
    '(document:mousemove)': 'follow($event)',
    '(window:scroll)': 'hide()',
  },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class BlockHandle {
  readonly editor = input.required<Editor>();

  private readonly menu = viewChild(CdkMenuTrigger);
  protected readonly held = signal<HeldBlock | null>(null);
  protected readonly index = computed(() => {
    const held = this.held();
    return held ? this.editor().state.doc.resolve(held.position).index() : 0;
  });
  protected readonly count = computed(() => (this.held() ? this.editor().state.doc.childCount : 0));

  protected follow({ clientX, clientY, buttons, target }: MouseEvent): void {
    const onHandle = (target as Element | null)?.closest?.('.block-handle,.float,.scrim');
    if (buttons || onHandle || this.menu()?.isOpen()) {
      return;
    }
    const { view, state } = this.editor();
    const area = view.dom.getBoundingClientRect();
    const beside =
      clientX >= area.left - ROOM_ON_THE_LEFT && clientX <= area.right + ROOM_ON_THE_RIGHT;
    const blocks = [...view.dom.children].filter((block) => {
      const { top, bottom } = block.getBoundingClientRect();
      return beside && clientY >= top - BETWEEN_BLOCKS && clientY <= bottom + BETWEEN_BLOCKS;
    });
    let held: HeldBlock | null = null;
    state.doc.forEach((_, position) => {
      const shown = view.nodeDOM(position);
      const block = blocks.find((other) => other === shown || other.contains(shown));
      if (block && !held) {
        held = { position, left: area.left - HANDLE_WIDTH, top: this.topOf(block) };
      }
    });
    this.held.set(held);
  }

  protected hide(): void {
    if (!this.menu()?.isOpen()) {
      this.held.set(null);
    }
  }

  protected addUnder(position: number): void {
    const block = this.editor().state.doc.nodeAt(position);
    if (!block) {
      return;
    }
    const blank = block.type.name === 'paragraph' && !block.content.size;
    const place = blank ? position : position + block.nodeSize;
    this.editor().view.focus();
    const chain = this.editor().chain();
    const prepared = blank ? chain : chain.insertContentAt(place, { type: 'paragraph' });
    prepared
      .setTextSelection(place + 1)
      .insertContent('/')
      .run();
    this.held.set(null);
  }

  protected drag({ dataTransfer }: DragEvent, position: number): void {
    const { view, state } = this.editor();
    const node = NodeSelection.create(state.doc, position);
    view.dispatch(state.tr.setSelection(node));
    const dragging = { slice: node.content(), move: true, node };
    view.dragging = dragging;
    dataTransfer?.setData('text/html', ' ');
    const shown = view.nodeDOM(position);
    if (shown instanceof Element) {
      dataTransfer?.setDragImage(shown, 0, 0);
    }
  }

  protected drop(): void {
    this.editor().view.dragging = null;
    this.held.set(null);
  }

  protected move(step: number): void {
    this.change((position, size) => {
      const { doc, tr } = this.editor().state;
      const block = doc.nodeAt(position);
      const passed = doc.child(this.index() + step).nodeSize;
      const place = step < 0 ? position - passed : position + passed;
      return block ? tr.delete(position, position + size).insert(place, block) : tr;
    });
  }

  protected repeat(): void {
    this.change((position, size) => {
      const { doc, tr } = this.editor().state;
      const block = doc.nodeAt(position);
      return block ? tr.insert(position + size, block) : tr;
    });
  }

  protected remove(): void {
    this.change((position, size) => this.editor().state.tr.delete(position, position + size));
  }

  private change(changed: (position: number, size: number) => Editor['state']['tr']): void {
    const position = this.held()?.position ?? 0;
    const size = this.editor().state.doc.nodeAt(position)?.nodeSize ?? 0;
    this.editor().view.dispatch(changed(position, size));
    this.held.set(null);
    this.editor().view.focus();
  }

  private topOf(block: Element): number {
    const { top, height } = block.getBoundingClientRect();
    const style = block.ownerDocument.defaultView?.getComputedStyle(block);
    const line = Math.min(height, parseFloat(style?.lineHeight ?? '') || TEXT_LINE);
    return top + (line - HANDLE_HEIGHT) / 2;
  }
}
