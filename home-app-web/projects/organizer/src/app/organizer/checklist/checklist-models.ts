export const CHECKLIST_KINDS = ['ONE_TIME', 'REUSABLE'] as const;
export type ChecklistKind = (typeof CHECKLIST_KINDS)[number];

export const LONGEST_CHECKLIST_NAME = 100;
export const LONGEST_ITEM = 200;
export const MOST_ITEMS = 200;

export interface ChecklistItem {
  readonly id: string;
  readonly text: string;
  readonly checked: boolean;
  readonly position: number;
}

export interface ChecklistDetails {
  readonly name: string;
  readonly kind: ChecklistKind;
}

export interface Checklist extends ChecklistDetails {
  readonly id: string;
  readonly items: readonly ChecklistItem[];
  readonly archivedOn?: string | null;
}

export interface ChecklistPlan extends ChecklistDetails {
  readonly id: string;
  readonly copyOf: string | null;
}

export interface TrashedChecklist {
  readonly id: string;
  readonly name: string;
  readonly trashedOn: string;
  readonly purgedOn: string;
}

export type ChecklistItemChange = Partial<Omit<ChecklistItem, 'id'>>;

/** Items by their id; null removes one, an unknown id with a text adds one. */
export type ChecklistChanges = Readonly<Record<string, ChecklistItemChange | null>>;

export interface ItemMove {
  readonly movedId: string;
  readonly replacedId: string;
}
