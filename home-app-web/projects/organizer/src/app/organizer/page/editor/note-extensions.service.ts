import { Injectable, inject } from '@angular/core';
import { TranslocoService } from '@jsverse/transloco';
import { Extensions } from '@tiptap/core';
import { TaskItem, TaskList } from '@tiptap/extension-list';
import { TableKit } from '@tiptap/extension-table';
import { Placeholder } from '@tiptap/extensions';
import StarterKit from '@tiptap/starter-kit';
import { drawingWith } from '../drawing/drawing-node';
import { NotePictureService } from '../note-picture.service';
import { BlockViewService } from './block-view.service';
import { codeBlockWith } from './code-node';
import { formulaBlockWith, formulaInlineWith } from './formula-node';
import { pictureWith } from './picture-node';

const WEB_ADDRESS = /^https?:\/\//i;
const NARROWEST_COLUMN = 80;

@Injectable({ providedIn: 'root' })
export class NoteExtensionsService {
  private readonly blockViewService = inject(BlockViewService);
  private readonly notePictureService = inject(NotePictureService);
  private readonly translocoService = inject(TranslocoService);

  extensions(enlarge: (pictureId: string) => void): Extensions {
    const urlOf = (id: string) => this.notePictureService.urlOf(id);
    return [
      StarterKit.configure({
        codeBlock: false,
        heading: { levels: [1, 2, 3] },
        link: {
          openOnClick: false,
          defaultProtocol: 'https',
          isAllowedUri: (url) => WEB_ADDRESS.test(url ?? ''),
        },
        dropcursor: { color: 'var(--accent)', width: 3 },
      }),
      codeBlockWith(this.blockViewService),
      formulaBlockWith(this.blockViewService),
      formulaInlineWith(this.blockViewService),
      pictureWith(this.blockViewService, { urlOf, enlarge }),
      drawingWith(this.blockViewService),
      TaskList,
      TaskItem.configure({ nested: true }),
      TableKit.configure({ table: { resizable: true, cellMinWidth: NARROWEST_COLUMN } }),
      Placeholder.configure({
        placeholder: ({ node }) => this.placeholderOf(node.type.name, node.attrs['level']),
      }),
    ];
  }

  private placeholderOf(type: string, level: number): string {
    switch (type) {
      case 'heading':
        return this.translocoService.translate(`organizer.page.block.heading${level}`);
      case 'paragraph':
        return this.translocoService.translate('organizer.page.writeHere');
      default:
        return '';
    }
  }
}
