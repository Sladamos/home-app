import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { Component, inject, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { APP_STORAGE, ClockService } from '@home-app/shell';
import { MemoryStorage } from '@home-app/shell/testing';
import { translationTesting } from '../../../testing/translation-testing';
import { ExpenseExtras } from './expense-extras';
import { ExpenseFields } from './expense-fields';
import { OperationDraft, OperationDraftService } from './operation-draft.service';

@Component({
  imports: [ExpenseExtras, ExpenseFields],
  template: `
    <app-expense-fields [draft]="draft()" [errors]="{}" (draftEdit)="draft.update($event)" />
    <app-expense-extras [draft]="draft()" (draftEdit)="draft.update($event)" />
  `,
})
class ExpenseHost {
  private readonly operationDraftService = inject(OperationDraftService);
  readonly draft = signal<OperationDraft>(
    this.operationDraftService.withSeveral(this.operationDraftService.empty('EXPENSE'), true),
  );
}

describe('expense fields', () => {
  it('keep every change made before the screen is drawn again', async () => {
    TestBed.configureTestingModule({
      imports: [translationTesting],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: APP_STORAGE, useValue: new MemoryStorage() },
        { provide: ClockService, useValue: { today: () => '2026-12-12' } },
      ],
    });
    const fixture = TestBed.createComponent(ExpenseHost);
    await fixture.whenStable();
    const { draft } = fixture.componentInstance;
    const before = draft().parts.length;
    const button = (testId: string): HTMLButtonElement =>
      fixture.nativeElement.querySelector(`[data-testid="${testId}"]`);

    button('part-add').click();
    button('part-add').click();
    button('part-WANT').click();
    button('marker-BIG').click();
    button('marker-UNEXPECTED').click();

    expect(draft().parts).toHaveLength(before + 2);
    expect(draft().parts[0].purpose).toBe('WANT');
    expect(draft().markers).toEqual(expect.arrayContaining(['BIG', 'UNEXPECTED']));
  });
});
