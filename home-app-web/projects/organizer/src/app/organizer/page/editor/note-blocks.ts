import { ChainedCommands } from '@tiptap/core';
import type {} from '@tiptap/extension-list';
import type {} from '@tiptap/extension-table';
import type {} from '@tiptap/starter-kit';
import { NoteIconName } from '../note-icon';
import { DRAWING } from '../drawing/drawing-node';
import { FORMULA_BLOCK } from './formula-node';

export const TEXT_BLOCK = 'text';
export const PICTURE_BLOCK = 'picture';

export interface NoteBlock {
  readonly name: string;
  readonly icon: NoteIconName | null;
  readonly sign: string;
  readonly shortcut: string;
  readonly insert: (chain: ChainedCommands) => ChainedCommands;
}

const FORMULA = [{ type: FORMULA_BLOCK }, { type: 'paragraph' }];
const DRAWING_AND_TEXT = [{ type: DRAWING }, { type: 'paragraph' }];
const TABLE = { rows: 3, cols: 3, withHeaderRow: true };

function block(
  name: string,
  icon: NoteIconName,
  shortcut: string,
  insert: NoteBlock['insert'],
): NoteBlock {
  return { name, icon, sign: '', shortcut, insert };
}

function heading(level: 1 | 2 | 3): NoteBlock {
  return {
    name: `heading${level}`,
    icon: null,
    sign: `H${level}`,
    shortcut: '#'.repeat(level),
    insert: (chain) => chain.setHeading({ level }),
  };
}

export const NOTE_BLOCKS: readonly NoteBlock[] = [
  block(TEXT_BLOCK, 'text', '', (chain) => chain.setParagraph()),
  heading(1),
  heading(2),
  heading(3),
  block('list', 'list', '-', (chain) => chain.toggleBulletList()),
  block('numbers', 'numbers', '1.', (chain) => chain.toggleOrderedList()),
  block('toDo', 'toDo', '[ ]', (chain) => chain.toggleTaskList()),
  block('table', 'table', '', (chain) => chain.insertTable(TABLE)),
  block(PICTURE_BLOCK, 'picture', 'Ctrl+V', (chain) => chain),
  block('drawing', 'pen', '', (chain) => chain.insertContent(DRAWING_AND_TEXT)),
  block('code', 'code', '```', (chain) => chain.setCodeBlock()),
  block('formula', 'formula', '$$', (chain) => chain.insertContent(FORMULA)),
  block('quote', 'quote', '>', (chain) => chain.setBlockquote()),
  block('line', 'line', '---', (chain) => chain.setHorizontalRule()),
];
