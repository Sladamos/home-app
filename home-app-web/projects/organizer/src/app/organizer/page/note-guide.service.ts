import { Injectable, inject } from '@angular/core';
import { TranslocoService } from '@jsverse/transloco';
import { NOTE_BLOCKS, NoteBlock, PICTURE_BLOCK, TEXT_BLOCK } from './editor/note-blocks';
import { NoteIconName } from './note-icon';

export interface GuideRow {
  readonly title: string;
  readonly names: readonly string[];
  readonly icon: NoteIconName | null;
  readonly command: string;
  readonly shortcuts: readonly string[];
  readonly takesFiles: boolean;
}

interface TextGuide {
  readonly name: string;
  readonly icon: NoteIconName | null;
  readonly shortcut: string;
}

export const TEXT_GUIDE: readonly TextGuide[] = [
  { name: 'bold', icon: null, shortcut: 'Ctrl+B' },
  { name: 'italic', icon: null, shortcut: 'Ctrl+I' },
  { name: 'underline', icon: null, shortcut: 'Ctrl+U' },
  { name: 'link', icon: 'link', shortcut: '' },
  { name: 'formula', icon: 'formula', shortcut: '$x^2$' },
];

@Injectable({ providedIn: 'root' })
export class NoteGuideService {
  private readonly translocoService = inject(TranslocoService);

  blocks(): readonly GuideRow[] {
    const headings = NOTE_BLOCKS.filter((block) => this.isHeading(block));
    const others = NOTE_BLOCKS.filter(
      (block) => !this.isHeading(block) && block.name !== TEXT_BLOCK,
    );
    const heading = this.translocoService.translate('organizer.page.guide.heading');
    return [this.rowOf(heading, headings), ...others.map((block) => this.blockRow(block))];
  }

  private blockRow(block: NoteBlock): GuideRow {
    const title = this.translocoService.translate(`organizer.page.block.${block.name}`);
    return this.rowOf(title, [block]);
  }

  private rowOf(title: string, blocks: readonly NoteBlock[]): GuideRow {
    const names = blocks.map(({ name }) => name);
    return {
      title,
      names,
      icon: blocks[0].icon,
      command: `/${title.toLowerCase()}`,
      shortcuts: blocks.map(({ shortcut }) => shortcut).filter(Boolean),
      takesFiles: names.includes(PICTURE_BLOCK),
    };
  }

  private isHeading({ icon }: NoteBlock): boolean {
    return !icon;
  }
}
