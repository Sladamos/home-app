import { Injectable, computed, inject } from '@angular/core';
import { TodayService } from '../dates/today.service';
import { TaskSearchService } from '../shared/task-search.service';
import { Warranty } from '../warranty/warranty-models';
import { WarrantyService } from '../warranty/warranty.service';
import { Equipment } from './equipment-models';
import { EquipmentService } from './equipment.service';

@Injectable({ providedIn: 'root' })
export class ShownEquipmentService {
  private readonly equipmentService = inject(EquipmentService);
  private readonly warrantyService = inject(WarrantyService);
  private readonly todayService = inject(TodayService);
  private readonly taskSearchService = inject(TaskSearchService);

  readonly found = computed(() =>
    this.equipmentService
      .equipment()
      .filter((equipment) => this.taskSearchService.matches(this.textOf(equipment)))
      .sort((first, second) => first.name.localeCompare(second.name, 'pl')),
  );

  warrantiesOf(equipmentId: string): readonly Warranty[] {
    const today = this.todayService.today();
    const own = this.warrantyService
      .warranties()
      .filter((warranty) => warranty.equipmentId === equipmentId)
      .sort((first, second) => first.validUntil.localeCompare(second.validUntil));
    const active = own.filter(({ validUntil }) => validUntil >= today);
    const over = own.filter(({ validUntil }) => validUntil < today).reverse();
    return [...active, ...over];
  }

  lastingWarrantyOf(equipmentId: string): Warranty | undefined {
    return this.warrantiesOf(equipmentId)
      .filter(({ validUntil }) => validUntil >= this.todayService.today())
      .at(-1);
  }

  private textOf({ name, model, serialNumber, description, entries }: Equipment): string {
    const written = entries.map(({ text }) => text);
    return [name, model, serialNumber, description, ...written].join('\n');
  }
}
