import { ApplicationRef, DOCUMENT, Injectable, inject } from '@angular/core';
import { ThemeService } from '@home-app/shell';
import { TranslocoService } from '@jsverse/transloco';
import { Editor } from '@tiptap/core';
import { DRAWING } from '../drawing/drawing-node';
import { NoteDrawingService } from '../drawing/note-drawing.service';
import { NoteExtensionsService } from '../editor/note-extensions.service';
import { NotePageText } from '../note-page-models';

@Injectable({ providedIn: 'root' })
export class NotePaperService {
  private readonly applicationRef = inject(ApplicationRef);
  private readonly document = inject(DOCUMENT);
  private readonly noteDrawingService = inject(NoteDrawingService);
  private readonly noteExtensionsService = inject(NoteExtensionsService);
  private readonly themeService = inject(ThemeService);
  private readonly translocoService = inject(TranslocoService);
  private clear: () => void = () => undefined;

  async print(name: string, pages: readonly NotePageText[]): Promise<void> {
    this.clear();
    const paper = this.document.createElement('div');
    paper.className = 'paper';
    this.document.body.append(paper);
    const editors = pages.map((page) => this.write(page, paper));
    const root = this.document.documentElement;
    const { title } = this.document;
    const window = this.document.defaultView;
    const clear = () => {
      window?.removeEventListener('afterprint', clear);
      editors.forEach((editor) => editor.destroy());
      paper.remove();
      root.dataset['theme'] = this.themeService.current();
      this.document.title = title;
      this.clear = () => undefined;
    };
    this.clear = clear;
    await this.settle(paper, editors);
    root.dataset['theme'] = 'light';
    this.document.title = name;
    window?.addEventListener('afterprint', clear);
    window?.print();
  }

  private write({ title, document }: NotePageText, paper: HTMLElement): Editor {
    const sheet = this.document.createElement('article');
    const heading = this.document.createElement('h1');
    const text = this.document.createElement('div');
    heading.textContent = title;
    heading.className = 'paper-title';
    sheet.append(heading, text);
    paper.append(sheet);
    const editor = new Editor({
      element: text,
      extensions: this.noteExtensionsService.extensions(() => undefined),
      content: JSON.parse(document),
      editable: false,
      enableContentCheck: true,
      onContentError: () => {
        text.before(this.translocoService.translate('organizer.page.unreadable'));
      },
    });
    sheet.classList.toggle('only-title', editor.isEmpty);
    return editor;
  }

  private async settle(paper: HTMLElement, editors: readonly Editor[]): Promise<void> {
    const drawings = editors.flatMap((editor) => this.drawingsIn(editor));
    const reading = drawings.map((id) => this.noteDrawingService.strokesOf(id));
    await Promise.allSettled(reading);
    await this.applicationRef.whenStable();
    const pictures = [...paper.querySelectorAll('img')].map((picture) => picture.decode());
    await Promise.allSettled(pictures);
    await this.document.fonts.ready;
  }

  private drawingsIn(editor: Editor): readonly string[] {
    const ids: string[] = [];
    editor.state.doc.descendants(({ type, attrs }) => {
      if (type.name === DRAWING && attrs['id']) {
        ids.push(attrs['id']);
      }
    });
    return ids;
  }
}
