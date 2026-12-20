import { Injectable } from '@angular/core';
import {
  ChecklistChanges,
  ChecklistItem,
  ChecklistItemChange,
  ItemMove,
  LONGEST_ITEM,
  MOST_ITEMS,
} from './checklist-models';

const BULLET = /^\s*[-–•*]\s+/;

@Injectable({ providedIn: 'root' })
export class ChecklistChangesService {
  applied(items: readonly ChecklistItem[], changes: ChecklistChanges): readonly ChecklistItem[] {
    const changed = new Map(items.map((item) => [item.id, item]));
    for (const [id, change] of Object.entries(changes)) {
      if (!change) {
        changed.delete(id);
        continue;
      }
      const item = changed.get(id) ?? this.newItem(id, change, [...changed.values()]);
      if (item) {
        changed.set(id, { ...item, ...change });
      }
    }
    return [...changed.values()].sort((first, second) => first.position - second.position);
  }

  reverse(items: readonly ChecklistItem[], changes: ChecklistChanges): ChecklistChanges {
    const before = new Map(items.map(({ id, ...item }) => [id, item]));
    return Object.fromEntries(Object.keys(changes).map((id) => [id, before.get(id) ?? null]));
  }

  moving(items: readonly ChecklistItem[], { movedId, replacedId }: ItemMove): ChecklistChanges {
    const ids = items.map(({ id }) => id);
    const order = ids.filter((id) => id !== movedId);
    order.splice(ids.indexOf(replacedId), 0, movedId);
    const moved = items.filter(({ id, position }) => order.indexOf(id) !== position);
    return Object.fromEntries(moved.map(({ id }) => [id, { position: order.indexOf(id) }]));
  }

  adding(lines: readonly string[]): ChecklistChanges {
    return Object.fromEntries(lines.map((text) => [crypto.randomUUID(), { text }]));
  }

  unticking(items: readonly ChecklistItem[]): ChecklistChanges {
    const checked = items.filter((item) => item.checked);
    return Object.fromEntries(checked.map(({ id }) => [id, { checked: false }]));
  }

  linesOf(text: string): readonly string[] {
    return text
      .split(/\r?\n/)
      .map((line) => line.replace(BULLET, '').replace(/\s+/g, ' ').trim())
      .filter(Boolean);
  }

  problemOf(items: readonly ChecklistItem[], lines: readonly string[]): string {
    if (lines.some((line) => line.length > LONGEST_ITEM)) {
      return 'organizer.validation.checklistItem';
    }
    return items.length + lines.length > MOST_ITEMS ? 'organizer.validation.checklistItems' : '';
  }

  private newItem(
    id: string,
    { text }: ChecklistItemChange,
    items: readonly ChecklistItem[],
  ): ChecklistItem | null {
    const position = Math.max(-1, ...items.map((item) => item.position)) + 1;
    return text ? { id, text, checked: false, position } : null;
  }
}
