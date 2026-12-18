import { Injectable, computed, inject } from '@angular/core';
import { TodayService } from '../dates/today.service';
import { TaskSearchService } from '../shared/task-search.service';
import { Warranty } from './warranty-models';
import { WarrantyService } from './warranty.service';

@Injectable({ providedIn: 'root' })
export class ShownWarrantyService {
  private readonly warrantyService = inject(WarrantyService);
  private readonly todayService = inject(TodayService);
  private readonly taskSearchService = inject(TaskSearchService);

  private readonly found = computed(() =>
    this.warrantyService
      .warranties()
      .filter(({ name, shop, description }) =>
        this.taskSearchService.matches([name, shop, description].join('\n')),
      )
      .sort(
        (first, second) =>
          first.validUntil.localeCompare(second.validUntil) ||
          first.name.localeCompare(second.name),
      ),
  );

  readonly active = computed(() => this.found().filter((warranty) => !this.isOver(warranty)));
  readonly over = computed(() =>
    this.found()
      .filter((warranty) => this.isOver(warranty))
      .reverse(),
  );
  readonly shops = computed(() => {
    const shops = this.warrantyService.warranties().map(({ shop }) => shop);
    return [...new Set(shops)].filter(Boolean).sort((first, second) => first.localeCompare(second));
  });

  remindedOn(date: string): readonly Warranty[] {
    return this.found().filter(({ reminder }) => reminder?.day === date);
  }

  endsSoon(warranty: Warranty): boolean {
    const { reminder } = warranty;
    return !this.isOver(warranty) && !!reminder && reminder.day <= this.todayService.today();
  }

  isOver({ validUntil }: Warranty): boolean {
    return validUntil < this.todayService.today();
  }
}
