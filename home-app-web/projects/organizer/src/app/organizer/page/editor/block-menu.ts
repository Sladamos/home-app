import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  Signal,
  afterRenderEffect,
  computed,
  inject,
  input,
  linkedSignal,
  output,
  signal,
  viewChildren,
} from '@angular/core';
import { NoteIcon } from '../note-icon';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { Editor } from '@tiptap/core';
import { Floating } from './floating';
import { NOTE_BLOCKS, NoteBlock, PICTURE_BLOCK } from './note-blocks';

const ASKED = /^\/([\p{L}\d ]*)$/u;
const OTHER_THINGS = '\ufffc';

interface AskedBlocks {
  readonly from: number;
  readonly to: number;
  readonly words: string;
}

@Component({
  selector: 'app-block-menu',
  imports: [NoteIcon, Floating, TranslocoDirective],
  template: `
    @if (shown(); as asked) {
      <div
        class="menu block-menu"
        role="listbox"
        data-testid="block-menu"
        [appFloating]="place(asked)"
        *transloco="let t"
        [attr.aria-label]="t('organizer.page.blocks')"
      >
        @for (block of found(); track block.name) {
          <button
            #option
            type="button"
            role="option"
            tabindex="-1"
            [attr.data-testid]="'block-' + block.name"
            [attr.aria-selected]="$index === at()"
            (mousemove)="at.set($index)"
            (mousedown)="$event.preventDefault()"
            (click)="choose(block)"
          >
            <span class="glyph">
              @if (block.icon; as icon) {
                <app-note-icon [name]="icon" />
              } @else {
                {{ block.sign }}
              }
            </span>
            {{ t('organizer.page.block.' + block.name) }}
            <kbd>{{ block.shortcut }}</kbd>
          </button>
        }
      </div>
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class BlockMenu {
  private readonly translocoService = inject(TranslocoService);

  readonly editor = input.required<Editor>();
  readonly moment = input.required<Signal<object>>();
  readonly pictureAsked = output();

  private readonly options = viewChildren<ElementRef<HTMLElement>>('option');
  private readonly dismissedAt = signal(-1);
  private readonly asked = computed(() => (this.moment()() ? this.askedIn(this.editor()) : null));
  protected readonly found = computed(() => {
    const words = this.asked()?.words ?? '';
    return NOTE_BLOCKS.filter(({ name }) => this.nameOf(name).includes(words));
  });
  protected readonly shown = computed(() => {
    const asked = this.asked();
    return asked && asked.from !== this.dismissedAt() && this.found().length ? asked : null;
  });
  protected readonly at = linkedSignal({ source: () => this.asked()?.words, computation: () => 0 });

  constructor() {
    afterRenderEffect(() => {
      const option = this.options().at(this.at());
      option?.nativeElement.scrollIntoView({ block: 'nearest' });
    });
    afterRenderEffect(() => {
      if (!this.asked()) {
        this.dismissedAt.set(-1);
      }
    });
  }

  takes({ key }: KeyboardEvent): boolean {
    const asked = this.shown();
    if (!asked) {
      return false;
    }
    switch (key) {
      case 'ArrowDown':
        this.move(1);
        return true;
      case 'ArrowUp':
        this.move(-1);
        return true;
      case 'Enter':
      case 'Tab':
        this.choose(this.found()[this.at()]);
        return true;
      case 'Escape':
        this.dismissedAt.set(asked.from);
        return true;
      default:
        return false;
    }
  }

  protected choose(block: NoteBlock): void {
    const asked = this.asked();
    if (!asked) {
      return;
    }
    this.editor().view.focus();
    const chain = this.editor().chain().deleteRange(asked);
    block.insert(chain).run();
    if (block.name === PICTURE_BLOCK) {
      this.pictureAsked.emit();
    }
  }

  protected place({ from }: AskedBlocks) {
    return this.moment()() && this.editor().view.coordsAtPos(from);
  }

  private move(step: number): void {
    const { length } = this.found();
    this.at.update((at) => (at + step + length) % length);
  }

  private askedIn({ state, isFocused }: Editor): AskedBlocks | null {
    const { $from, empty } = state.selection;
    const { parent, parentOffset } = $from;
    if (!empty || !isFocused || parent.type.name !== 'paragraph') {
      return null;
    }
    const before = parent.textBetween(0, parentOffset, undefined, OTHER_THINGS);
    const words = ASKED.exec(before)?.[1];
    return words === undefined
      ? null
      : { from: $from.start(), to: $from.pos, words: words.toLowerCase() };
  }

  private nameOf(name: string): string {
    return this.translocoService.translate(`organizer.page.block.${name}`).toLowerCase();
  }
}
