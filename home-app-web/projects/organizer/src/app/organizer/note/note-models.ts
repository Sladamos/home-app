export const NOTE_COLOURS = ['YELLOW', 'ORANGE', 'PINK', 'VIOLET', 'BLUE', 'GREEN'] as const;
export type NoteColour = (typeof NOTE_COLOURS)[number];

export const LONGEST_NOTE = 1000;

export interface StickyNoteContent {
  readonly text: string;
  readonly colour: NoteColour;
}

export interface StickyNotePlan extends StickyNoteContent {
  readonly id: string;
}

export interface StickyNote extends StickyNotePlan {
  readonly addedOn: string;
}

export interface TrashedStickyNote extends StickyNotePlan {
  readonly trashedOn: string;
  readonly purgedOn: string;
}
