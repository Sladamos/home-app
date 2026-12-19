import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  ElementRef,
  afterNextRender,
  inject,
  input,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { Editor, EditorEvents } from '@tiptap/core';
import { EditorView } from '@tiptap/pm/view';
import { NotePictureService } from '../note-picture.service';
import { BlockHandle } from './block-handle';
import { BlockMenu } from './block-menu';
import { NoteExtensionsService } from './note-extensions.service';
import { PICTURE } from './picture-node';
import { SelectionTools } from './selection-tools';
import { TableTools } from './table-tools';

@Component({
  selector: 'app-note-editor',
  imports: [BlockHandle, BlockMenu, SelectionTools, TableTools, TranslocoDirective],
  template: `
    <div #place class="note-text" data-testid="note-content"></div>
    <ng-container *transloco="let t">
      @if (editor(); as editor) {
        <app-block-menu [editor]="editor" [moment]="moment()" (pictureAsked)="pictures.click()" />
        <app-selection-tools [editor]="editor" [moment]="moment()" />
        <app-table-tools [editor]="editor" [moment]="moment()" />
        <app-block-handle [editor]="editor" />
      }
      @if (unreadable()) {
        <p class="empty" role="alert" data-testid="note-unreadable">
          {{ t('organizer.page.unreadable') }}
        </p>
      }
      <input
        #pictures
        type="file"
        accept="image/*"
        multiple
        hidden
        data-testid="picture-file"
        [attr.aria-label]="t('organizer.page.block.picture')"
        (change)="choosePictures(pictures)"
      />
    </ng-container>
  `,
  host: {
    '(window:scroll)': 'follow()',
    '(window:resize)': 'follow()',
  },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class NoteEditor {
  private readonly noteExtensionsService = inject(NoteExtensionsService);
  private readonly notePictureService = inject(NotePictureService);
  private readonly translocoService = inject(TranslocoService);

  readonly document = input.required<string>();
  readonly written = output<string>();
  readonly pictureEnlarged = output<string>();

  private readonly place = viewChild.required<ElementRef<HTMLElement>>('place');
  private readonly blockMenu = viewChild(BlockMenu);
  private readonly selectionTools = viewChild(SelectionTools);
  protected readonly editor = signal<Editor | null>(null);
  protected readonly moment = signal<object>({});
  protected readonly unreadable = signal(false);
  private shown = '';

  constructor() {
    afterNextRender(() => this.start());
    inject(DestroyRef).onDestroy(() => this.editor()?.destroy());
  }

  focusStart(): void {
    const editor = this.editor();
    editor?.view.focus();
    editor?.commands.setTextSelection(0);
  }

  protected follow(): void {
    this.moment.set({});
  }

  protected choosePictures(input: HTMLInputElement): void {
    const files = [...(input.files ?? [])];
    input.value = '';
    this.addPictures(files, this.editor()?.state.selection.from ?? 0);
  }

  private start(): void {
    const editor = new Editor({
      element: this.place().nativeElement,
      extensions: this.noteExtensionsService.extensions((id) => this.pictureEnlarged.emit(id)),
      content: JSON.parse(this.document()),
      enableContentCheck: true,
      onContentError: () => this.unreadable.set(true),
      editorProps: {
        attributes: {
          'aria-label': this.translocoService.translate('organizer.page.content'),
          'aria-multiline': 'true',
          role: 'textbox',
          spellcheck: 'true',
        },
        handleKeyDown: (_, event) => this.blockMenu()?.takes(event) ?? false,
        handleClick: (_, position, event) => this.openLink(position, event),
        handlePaste: (view, event) => this.paste(view, event),
        handleDrop: (view, event, _, moved) => !moved && this.dropPictures(view, event),
      },
    });
    if (this.unreadable()) {
      editor.destroy();
      return;
    }
    editor.view.dispatch(editor.state.tr);
    this.shown = JSON.stringify(editor.getJSON());
    editor.on('transaction', () => this.follow());
    editor.on('focus', () => this.follow());
    editor.on('blur', () => this.follow());
    editor.on('update', () => this.report(editor));
    this.editor.set(editor);
  }

  private report(editor: Editor): void {
    const document = JSON.stringify(editor.getJSON());
    if (document !== this.shown) {
      this.shown = document;
      this.written.emit(document);
    }
  }

  private openLink(position: number, { target, ctrlKey, metaKey }: MouseEvent): boolean {
    const link = (target as Element).closest('a');
    const editor = this.editor();
    if (!link || !editor) {
      return false;
    }
    if (ctrlKey || metaKey) {
      link.ownerDocument.defaultView?.open(link.href, '_blank', 'noopener');
    } else {
      editor.commands.setTextSelection(position);
      this.selectionTools()?.askLink();
    }
    return true;
  }

  private paste({ state, dom }: EditorView, { clipboardData }: ClipboardEvent): boolean {
    const template = dom.ownerDocument.createElement('template');
    template.innerHTML = clipboardData?.getData('text/html') ?? '';
    const hasText = !!template.content.textContent?.trim();
    return !hasText && this.addPictures(this.picturesIn(clipboardData), state.selection.from);
  }

  private dropPictures(view: EditorView, event: DragEvent): boolean {
    const place = view.posAtCoords({ left: event.clientX, top: event.clientY });
    return this.addPictures(this.picturesIn(event.dataTransfer), place?.pos ?? 0);
  }

  private picturesIn(data: DataTransfer | null): readonly File[] {
    return [...(data?.files ?? [])].filter(({ type }) => type.startsWith('image/'));
  }

  private addPictures(files: readonly File[], position: number): boolean {
    const editor = this.editor();
    if (!files.length || !editor) {
      return false;
    }
    let place = position;
    const keepPlace = ({ transaction }: EditorEvents['transaction']) => {
      place = transaction.mapping.map(place);
    };
    editor.on('transaction', keepPlace);
    const adding = this.notePictureService.add(files, (id) => {
      if (!editor.isDestroyed) {
        editor.commands.insertContentAt(place, { type: PICTURE, attrs: { id } });
      }
    });
    void adding.finally(() => editor.off('transaction', keepPlace));
    return true;
  }
}
