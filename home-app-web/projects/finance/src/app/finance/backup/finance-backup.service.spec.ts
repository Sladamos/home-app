import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ConfirmService, ToastService } from '@home-app/shell';
import { translationTesting } from '../../../testing/translation-testing';
import { FinanceService } from '../data/finance.service';
import { FinanceBackupService } from './finance-backup.service';

describe('FinanceBackupService', () => {
  let financeBackupService: FinanceBackupService;
  let confirmService: ConfirmService;
  let backend: HttpTestingController;
  const file = new Blob(['backup']);

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [translationTesting],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    financeBackupService = TestBed.inject(FinanceBackupService);
    confirmService = TestBed.inject(ConfirmService);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => backend.verify());

  function shownToast(): string | undefined {
    return TestBed.inject(ToastService).current()?.messageKey;
  }

  function inspect(): void {
    financeBackupService.restore(file);
    backend
      .expectOne('/api/finance/backup/summary')
      .flush({ createdAt: '2026-12-11T12:30:00', operations: 3 });
  }

  it('asks before loading and tells what the file contains', () => {
    financeBackupService.restore(file);
    expect(financeBackupService.work()).toBe('checking');
    backend
      .expectOne('/api/finance/backup/summary')
      .flush({ createdAt: '2026-12-11T12:30:00', operations: 3 });

    const question = confirmService.current();
    expect(question?.params?.['date']).toBe('11 grudnia 2026, 12:30');
    expect(question?.params?.['operations']).toBe('3 operacje');
    expect(question?.params?.['current']).toBe('0 operacji');
    expect(financeBackupService.busy()).toBe(false);
  });

  it('sends the file after the answer and loads everything again', () => {
    const load = vi.spyOn(TestBed.inject(FinanceService), 'load').mockReturnValue();
    inspect();

    confirmService.confirm();
    expect(financeBackupService.work()).toBe('restoring');
    const restoring = backend.expectOne('/api/finance/backup');
    expect(restoring.request.method).toBe('PUT');
    expect(restoring.request.body).toBe(file);
    restoring.flush(null);

    expect(load).toHaveBeenCalledOnce();
    expect(shownToast()).toBe('finance.backup.restored');
    expect(financeBackupService.busy()).toBe(false);
  });

  it('changes nothing when the answer is no', () => {
    inspect();

    confirmService.cancel();

    expect(confirmService.current()).toBeNull();
    expect(financeBackupService.busy()).toBe(false);
  });

  it('does not ask about a file that is not a backup', () => {
    financeBackupService.restore(file);
    backend
      .expectOne('/api/finance/backup/summary')
      .flush(
        { messageKey: 'finance.backup.format' },
        { status: 422, statusText: 'Unprocessable Content' },
      );

    expect(confirmService.current()).toBeNull();
    expect(shownToast()).toBe('finance.backup.format');
    expect(financeBackupService.busy()).toBe(false);
  });

  it('clears the previous message when new work starts', () => {
    TestBed.inject(ToastService).show({ messageKey: 'finance.backup.downloaded' });

    financeBackupService.restore(file);

    expect(shownToast()).toBeUndefined();
    backend.expectOne('/api/finance/backup/summary');
  });

  it('keeps working after a download that failed', () => {
    financeBackupService.download();
    expect(financeBackupService.work()).toBe('downloading');
    backend.expectOne('/api/finance/backup').error(new ProgressEvent('error'));

    expect(shownToast()).toBe('finance.error.offline');
    expect(financeBackupService.busy()).toBe(false);
  });
});
