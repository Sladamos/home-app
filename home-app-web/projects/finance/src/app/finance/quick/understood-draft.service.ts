import { Injectable, inject } from '@angular/core';
import { OperationDraft, OperationDraftService } from '../dialog/operation-draft.service';
import { UnderstoodExpense } from './expense-text.service';

@Injectable({ providedIn: 'root' })
export class UnderstoodDraftService {
  private readonly operationDraftService = inject(OperationDraftService);

  draftOf({ kindId, purpose, ...details }: UnderstoodExpense): OperationDraft {
    const part = { ...this.operationDraftService.emptyPart(), kindId, purpose };
    return { ...this.operationDraftService.empty('EXPENSE'), ...details, parts: [part] };
  }
}
