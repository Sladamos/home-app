import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ConfirmService, ToastService } from '@home-app/shell';
import { translationTesting } from '../../../testing/translation-testing';
import { OrganizerLoadingService } from '../data/organizer-loading.service';
import { OrganizerBackupService } from './organizer-backup.service';

describe('OrganizerBackupService', () => {
  let organizerBackupService: OrganizerBackupService;
  let confirmService: ConfirmService;
  let backend: HttpTestingController;
  const file = new Blob(['backup']);

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [translationTesting],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    organizerBackupService = TestBed.inject(OrganizerBackupService);
    confirmService = TestBed.inject(ConfirmService);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => backend.verify());

  function shownToast(): string | undefined {
    return TestBed.inject(ToastService).current()?.messageKey;
  }

  function inspect(): void {
    organizerBackupService.restore(file);
    backend.expectOne('/api/organizer/backup/summary').flush({
      createdAt: '2026-12-11T12:30:00',
      tasks: 3,
      warranties: 2,
      equipment: 1,
      stickyNotes: 4,
      checklists: 5,
      notePages: 5,
    });
  }

  it('asks before loading and tells what the file contains', () => {
    organizerBackupService.restore(file);
    expect(organizerBackupService.work()).toBe('checking');
    backend.expectOne('/api/organizer/backup/summary').flush({
      createdAt: '2026-12-11T12:30:00',
      tasks: 3,
      warranties: 2,
      equipment: 1,
      stickyNotes: 4,
      checklists: 5,
      notePages: 5,
    });

    const question = confirmService.current();
    expect(question?.params?.['date']).toBe('11 grudnia 2026, 12:30');
    expect(question?.params?.['tasks']).toBe(
      '3 zadania, 5 notatek, 4 karteczki, 5 list, 2 gwarancje, 1 sprzęt',
    );
    expect(question?.params?.['current']).toBe(
      '0 zadań, 0 notatek, 0 karteczek, 0 list, 0 gwarancji, 0 sprzętów',
    );
    expect(organizerBackupService.busy()).toBe(false);
  });

  it('sends the file after the answer and loads everything again', () => {
    const load = vi.spyOn(TestBed.inject(OrganizerLoadingService), 'load').mockReturnValue();
    inspect();

    confirmService.confirm();
    expect(organizerBackupService.work()).toBe('restoring');
    const restoring = backend.expectOne('/api/organizer/backup');
    expect(restoring.request.method).toBe('PUT');
    expect(restoring.request.body).toBe(file);
    restoring.flush(null);

    expect(load).toHaveBeenCalledOnce();
    expect(shownToast()).toBe('organizer.backup.restored');
    expect(organizerBackupService.busy()).toBe(false);
  });

  it('changes nothing when the answer is no', () => {
    inspect();

    confirmService.cancel();

    expect(confirmService.current()).toBeNull();
    expect(organizerBackupService.busy()).toBe(false);
  });

  it('does not ask about a file that is not a backup', () => {
    organizerBackupService.restore(file);
    backend
      .expectOne('/api/organizer/backup/summary')
      .flush(
        { messageKey: 'organizer.backup.format' },
        { status: 422, statusText: 'Unprocessable Content' },
      );

    expect(confirmService.current()).toBeNull();
    expect(shownToast()).toBe('organizer.backup.format');
    expect(organizerBackupService.busy()).toBe(false);
  });

  it('clears the previous message when new work starts', () => {
    TestBed.inject(ToastService).show({ messageKey: 'organizer.backup.downloaded' });

    organizerBackupService.restore(file);

    expect(shownToast()).toBeUndefined();
    backend.expectOne('/api/organizer/backup/summary');
  });

  it('keeps working after a download that failed', () => {
    organizerBackupService.download();
    expect(organizerBackupService.work()).toBe('downloading');
    backend.expectOne('/api/organizer/backup').error(new ProgressEvent('error'));

    expect(shownToast()).toBe('organizer.error.offline');
    expect(organizerBackupService.busy()).toBe(false);
  });
});
