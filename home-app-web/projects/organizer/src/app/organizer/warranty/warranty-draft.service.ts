import { Injectable, inject } from '@angular/core';
import { Interval } from '../data/organizer-models';
import { CalendarDayService } from '../dates/calendar-day.service';
import { TodayService } from '../dates/today.service';
import { DraftInterval, TaskDraftService } from '../dialog/task-draft.service';
import { DraftProof, Warranty, WarrantyPlan } from './warranty-models';

export const WARRANTY_PERIODS = ['1', '2', '3', '5', 'DATE'] as const;
export type WarrantyPeriod = (typeof WARRANTY_PERIODS)[number];
export const WARRANTY_REMINDERS = ['MONTH', 'OTHER', 'NONE'] as const;
export type DraftWarrantyReminder = (typeof WARRANTY_REMINDERS)[number];

export interface WarrantyDraft {
  readonly name: string;
  readonly proofs: readonly DraftProof[];
  readonly boughtOn: string;
  readonly shop: string;
  readonly period: WarrantyPeriod;
  readonly validUntil: string;
  readonly reminder: DraftWarrantyReminder;
  readonly before: DraftInterval;
  readonly description: string;
  readonly equipmentId: string;
}

export interface WarrantyStart {
  readonly name: string;
  readonly boughtOn: string;
  readonly equipmentId: string;
}

export interface WarrantyDraftErrors {
  readonly name?: string;
  readonly validUntil?: string;
  readonly reminder?: string;
}

const MONTH: Interval = { count: 1, unit: 'MONTH' };

@Injectable({ providedIn: 'root' })
export class WarrantyDraftService {
  private readonly todayService = inject(TodayService);
  private readonly calendarDayService = inject(CalendarDayService);
  private readonly taskDraftService = inject(TaskDraftService);

  empty(): WarrantyDraft {
    return {
      name: '',
      proofs: [],
      boughtOn: this.todayService.today(),
      shop: '',
      period: '2',
      validUntil: '',
      reminder: 'MONTH',
      before: { count: '2', unit: 'WEEK' },
      description: '',
      equipmentId: '',
    };
  }

  draftFrom({ boughtOn, ...start }: WarrantyStart): WarrantyDraft {
    return this.withPurchaseDay({ ...this.empty(), ...start }, boughtOn);
  }

  draftOf(warranty: Warranty): WarrantyDraft {
    const { name, shop, description, boughtOn, validUntil, reminder, equipmentId } = warranty;
    const facts = { name, shop, description, boughtOn, validUntil, equipmentId };
    const known = { ...this.empty(), ...facts };
    const period = WARRANTY_PERIODS.find(
      (candidate) => this.validUntilOf({ ...known, period: candidate }) === validUntil,
    );
    const before = reminder && {
      count: String(reminder.before.count),
      unit: reminder.before.unit,
    };
    return {
      ...known,
      period: period ?? 'DATE',
      proofs: warranty.proofs.map((proof) => ({ ...proof, content: null })),
      reminder: this.reminderChoice(reminder?.before ?? null),
      ...(before && { before }),
    };
  }

  startOf(draft: WarrantyDraft): Omit<WarrantyPlan, 'id'> {
    return {
      name: draft.name.trim(),
      shop: draft.shop.trim(),
      description: draft.description.trim(),
      boughtOn: draft.boughtOn,
      validUntil: this.validUntilOf(draft),
      reminder: this.reminderOf(draft),
      equipmentId: draft.equipmentId,
    };
  }

  validUntilOf({ period, boughtOn, validUntil }: WarrantyDraft): string {
    if (period === 'DATE') {
      return validUntil;
    }
    const years: Interval = { count: Number(period), unit: 'YEAR' };
    return boughtOn && this.calendarDayService.plus(boughtOn, years);
  }

  withPurchaseDay(draft: WarrantyDraft, boughtOn: string): WarrantyDraft {
    return { ...(boughtOn ? draft : this.withPeriod(draft, 'DATE')), boughtOn };
  }

  withPeriod(draft: WarrantyDraft, period: WarrantyPeriod): WarrantyDraft {
    return { ...draft, period, validUntil: this.validUntilOf(draft) };
  }

  errorsOf(draft: WarrantyDraft): WarrantyDraftErrors {
    const validUntil = this.validUntilOf(draft);
    const badReminder =
      draft.reminder === 'OTHER' && !this.taskDraftService.isInterval(draft.before);
    return {
      ...(!draft.name.trim() && { name: 'organizer.error.name' }),
      ...(validUntil < draft.boughtOn && { validUntil: 'organizer.validation.warrantyDates' }),
      ...(!validUntil && { validUntil: 'organizer.error.date' }),
      ...(badReminder && { reminder: 'organizer.error.count' }),
    };
  }

  private reminderOf({ reminder, before }: WarrantyDraft): Interval | null {
    switch (reminder) {
      case 'MONTH':
        return MONTH;
      case 'OTHER':
        return { count: Number(before.count), unit: before.unit };
      case 'NONE':
        return null;
    }
  }

  private reminderChoice(before: Interval | null): DraftWarrantyReminder {
    if (!before) {
      return 'NONE';
    }
    return before.count === MONTH.count && before.unit === MONTH.unit ? 'MONTH' : 'OTHER';
  }
}
