export const LONGEST_PAGE_TITLE = 200;
export const TOP = '';

export interface NotePagePlan {
  readonly id: string;
  readonly parentId: string;
}

export interface NotePage extends NotePagePlan {
  readonly title: string;
  readonly pinned: boolean;
}

export interface NotePagePlace extends NotePagePlan {
  readonly beforeId: string;
}

export interface NotePageText {
  readonly title: string;
  readonly document: string;
}

export interface NotePageContent extends NotePageText {
  readonly revision: number;
}

export interface FoundNotePage {
  readonly id: string;
  readonly excerpt: string;
}

export interface TrashedNotePage {
  readonly id: string;
  readonly title: string;
  readonly subpages: number;
  readonly trashedOn: string;
  readonly purgedOn: string;
}
