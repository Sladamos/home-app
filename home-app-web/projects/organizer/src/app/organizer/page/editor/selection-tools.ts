import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  computed,
  effect,
  input,
  signal,
  viewChild,
} from '@angular/core';
import { NoteIcon } from '../note-icon';
import { TranslocoDirective } from '@jsverse/transloco';
import { Editor } from '@tiptap/core';
import type {} from '@tiptap/starter-kit';
import { TextSelection } from '@tiptap/pm/state';
import { Floating } from './floating';

const WEB_ADDRESS = /^https?:\/\//i;

export const TEXT_MARKS = ['bold', 'italic', 'underline', 'strike', 'code'] as const;
type TextMark = (typeof TEXT_MARKS)[number];

interface AskedLink {
  readonly from: number;
  readonly to: number;
  readonly address: string;
}

@Component({
  selector: 'app-selection-tools',
  imports: [NoteIcon, Floating, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      @if (asked(); as link) {
        <form
          class="bubble link-form"
          data-testid="link-form"
          [appFloating]="placeOf(link)"
          [above]="true"
          [centred]="true"
          (submit)="saveLink($event, address.value)"
          (keydown.escape)="leave($event)"
          (focusout)="leaveOutside($event)"
        >
          <input
            #address
            type="text"
            inputmode="url"
            placeholder="https://"
            data-testid="link-address"
            [attr.aria-label]="t('organizer.page.link.address')"
            [value]="link.address"
          />
          <button type="submit" data-testid="link-save">
            {{ t(link.address ? 'organizer.page.link.change' : 'organizer.add') }}
          </button>
          @if (link.address) {
            <button type="button" data-testid="link-remove" (click)="saveLink($event, '')">
              {{ t('organizer.remove') }}
            </button>
          }
        </form>
      } @else if (selected(); as selected) {
        <div
          class="bubble"
          role="toolbar"
          data-testid="selection-tools"
          [appFloating]="placeOf(selected)"
          [above]="true"
          [centred]="true"
          [attr.aria-label]="t('organizer.page.marks')"
          (mousedown)="$event.preventDefault()"
        >
          @for (mark of marks; track mark) {
            <button
              type="button"
              [class]="'mark-' + mark"
              [attr.data-testid]="'mark-' + mark"
              [attr.aria-pressed]="isActive(mark)"
              [attr.aria-label]="t('organizer.page.mark.' + mark)"
              [attr.title]="t('organizer.page.mark.' + mark)"
              (click)="toggle(mark)"
            >
              @if (mark === 'code') {
                <app-note-icon name="code" />
              } @else {
                <span>{{ t('organizer.page.markSign.' + mark) }}</span>
              }
            </button>
          }
          <button
            type="button"
            data-testid="mark-link"
            [attr.aria-pressed]="isActive('link')"
            [attr.aria-label]="t('organizer.page.link.address')"
            [attr.title]="t('organizer.page.link.address')"
            (click)="askLink()"
          >
            <app-note-icon name="link" />
          </button>
        </div>
      }
    </ng-container>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SelectionTools {
  readonly editor = input.required<Editor>();
  readonly moment = input.required<object>();

  protected readonly marks = TEXT_MARKS;
  protected readonly asked = signal<AskedLink | null>(null);
  private readonly address = viewChild<ElementRef<HTMLInputElement>>('address');
  protected readonly selected = computed(() =>
    this.moment() ? this.selectedIn(this.editor()) : null,
  );

  constructor() {
    effect(() => this.address()?.nativeElement.focus());
  }

  askLink(): void {
    const editor = this.editor();
    editor.chain().extendMarkRange('link').run();
    const { from, to } = editor.state.selection;
    this.asked.set({ from, to, address: editor.getAttributes('link')['href'] ?? '' });
  }

  protected isActive(mark: string): boolean {
    return !!this.moment() && this.editor().isActive(mark);
  }

  protected toggle(mark: TextMark): void {
    this.editor().view.focus();
    this.editor().chain().toggleMark(mark).run();
  }

  protected saveLink(event: Event, written: string): void {
    event.preventDefault();
    const asked = this.asked();
    if (!asked) {
      return;
    }
    const address = written.trim();
    const href = !address || WEB_ADDRESS.test(address) ? address : `https://${address}`;
    this.editor().view.focus();
    const chain = this.editor().chain().setTextSelection(asked);
    (href ? chain.setLink({ href }) : chain.unsetLink()).run();
    this.asked.set(null);
  }

  protected leave(event: Event): void {
    event.preventDefault();
    this.asked.set(null);
    this.editor().view.focus();
  }

  protected leaveOutside({ currentTarget, relatedTarget }: FocusEvent): void {
    if (!(currentTarget as HTMLElement).contains(relatedTarget as HTMLElement | null)) {
      this.asked.set(null);
    }
  }

  protected placeOf({ from, to }: { readonly from: number; readonly to: number }) {
    const { view } = this.editor();
    const start = view.coordsAtPos(from);
    const end = view.coordsAtPos(to);
    const { left: edge, width } = view.dom.getBoundingClientRect();
    const left = start.top === end.top ? (start.left + end.left) / 2 : edge + width / 2;
    return this.moment() && { left, top: start.top, bottom: end.bottom };
  }

  private selectedIn({ state, isFocused }: Editor) {
    const { selection, doc } = state;
    const { from, to } = selection;
    const chosen = selection instanceof TextSelection && doc.textBetween(from, to).trim();
    const inCode = selection.$from.parent.type.name === 'codeBlock';
    return isFocused && chosen && !inCode ? { from, to } : null;
  }
}
