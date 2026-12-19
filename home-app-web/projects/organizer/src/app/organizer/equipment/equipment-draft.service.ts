import { Injectable, inject } from '@angular/core';
import { TodayService } from '../dates/today.service';
import {
  DraftManualFile,
  DraftPhoto,
  Equipment,
  EquipmentChange,
  EquipmentFacts,
} from './equipment-models';

export interface EquipmentDraft extends EquipmentFacts {
  readonly manualLink: string;
  readonly photo: DraftPhoto | null;
  readonly manualFile: DraftManualFile | null;
  readonly warrantyIds: readonly string[];
}

export interface EquipmentDraftErrors {
  readonly name?: string;
  readonly manualLink?: string;
}

const SCHEME = /^[a-z][a-z\d+.-]*:/i;
const WEB_PROTOCOLS = ['http:', 'https:'];

@Injectable({ providedIn: 'root' })
export class EquipmentDraftService {
  private readonly todayService = inject(TodayService);

  empty(): EquipmentDraft {
    return {
      name: '',
      model: '',
      serialNumber: '',
      description: '',
      boughtOn: this.todayService.today(),
      manualLink: '',
      photo: null,
      manualFile: null,
      warrantyIds: [],
    };
  }

  draftOf(equipment: Equipment, warrantyIds: readonly string[]): EquipmentDraft {
    const { name, model, serialNumber, description, boughtOn, photo, manual } = equipment;
    return {
      name,
      model,
      serialNumber,
      description,
      boughtOn,
      manualLink: manual.link,
      photo: photo && { ...photo, content: null },
      manualFile: manual.fileName ? { name: manual.fileName, content: null } : null,
      warrantyIds,
    };
  }

  changeOf(id: string, draft: EquipmentDraft): EquipmentChange {
    const { boughtOn, photo, manualFile, warrantyIds } = draft;
    const plan = {
      id,
      name: draft.name.trim(),
      model: draft.model.trim(),
      serialNumber: draft.serialNumber.trim(),
      description: draft.description.trim(),
      boughtOn,
      manualLink: this.fullLink(draft),
    };
    return { plan, photo, manualFile, warrantyIds };
  }

  errorsOf(draft: EquipmentDraft): EquipmentDraftErrors {
    const link = this.fullLink(draft);
    return {
      ...(!draft.name.trim() && { name: 'organizer.error.name' }),
      ...(link && !this.isWebAddress(link) && { manualLink: 'organizer.validation.manualLink' }),
    };
  }

  private fullLink({ manualLink }: EquipmentDraft): string {
    const link = manualLink.trim();
    return !link || SCHEME.test(link) ? link : `https://${link}`;
  }

  private isWebAddress(link: string): boolean {
    const address = URL.canParse(link) ? new URL(link) : null;
    return !!address?.hostname && WEB_PROTOCOLS.includes(address.protocol) && !/\s/.test(link);
  }
}
