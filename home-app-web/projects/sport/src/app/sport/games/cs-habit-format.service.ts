import { Injectable, inject } from '@angular/core';
import { LocalFormatService } from '@home-app/shell';
import { CsHabitName } from '../data/games-models';

interface HabitUnit {
  readonly digits: number;
  readonly suffix: string;
}

const UNITS: Readonly<Record<CsHabitName, HabitUnit>> = {
  UTILITY_ON_DEATH: { digits: 0, suffix: ' $' },
  REFRAGS: { digits: 0, suffix: '%' },
  COUNTER_STRAFING: { digits: 0, suffix: '%' },
  CROSSHAIR_PLACEMENT: { digits: 1, suffix: '°' },
  TEAMFLASHES: { digits: 2, suffix: '' },
  REACTION_TIME: { digits: 0, suffix: ' ms' },
  HEADSHOT_ACCURACY: { digits: 0, suffix: '%' },
  SPRAY_ACCURACY: { digits: 0, suffix: '%' },
  SPOTTED_ACCURACY: { digits: 0, suffix: '%' },
  ENEMY_FLASHES: { digits: 1, suffix: ' s' },
};

@Injectable({ providedIn: 'root' })
export class CsHabitFormatService {
  private readonly localFormatService = inject(LocalFormatService);

  valueOf(habit: CsHabitName, value: number): string {
    const unit = UNITS[habit];
    return this.localFormatService.number(value, unit.digits) + unit.suffix;
  }

  endOf(habit: CsHabitName, value: number): string {
    const digits = Number.isInteger(value) ? 0 : UNITS[habit].digits;
    return this.localFormatService.number(value, digits) + UNITS[habit].suffix;
  }
}
