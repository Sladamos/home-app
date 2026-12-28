import { Injectable, inject } from '@angular/core';
import { Weight, WeightPlan } from '../data/sport-models';
import { SportTextService } from '../shared/sport-text.service';

const LIGHTEST_GRAMS = 20_000;
const HEAVIEST_GRAMS = 400_000;

export interface WeightDraft {
  readonly id: string;
  readonly day: string;
  readonly kilograms: string;
}

export type WeightDraftErrors = Partial<Record<'day' | 'kilograms', string>>;

@Injectable({ providedIn: 'root' })
export class WeightDraftService {
  private readonly sportTextService = inject(SportTextService);

  empty(id: string, day: string): WeightDraft {
    return { id, day, kilograms: '' };
  }

  draftOf(weight: Weight): WeightDraft {
    const kilograms = this.sportTextService.kilogramsToType(weight.grams);
    return { id: weight.id, day: weight.day, kilograms };
  }

  errorsOf(draft: WeightDraft, weights: readonly Weight[]): WeightDraftErrors {
    const errors: Record<string, string> = {};
    const dayTaken = weights.some((weight) => weight.day === draft.day && weight.id !== draft.id);
    if (!draft.day) {
      errors['day'] = 'sport.validation.weightDay';
    } else if (dayTaken) {
      errors['day'] = 'sport.weight.dayTaken';
    }
    if (this.gramsOf(draft) === null) {
      errors['kilograms'] = 'sport.validation.weight';
    }
    return errors;
  }

  planOf(draft: WeightDraft): WeightPlan {
    return { day: draft.day, grams: this.gramsOf(draft) ?? 0 };
  }

  private gramsOf(draft: WeightDraft): number | null {
    const grams = this.sportTextService.readKilograms(draft.kilograms);
    return grams !== null && grams >= LIGHTEST_GRAMS && grams <= HEAVIEST_GRAMS ? grams : null;
  }
}
