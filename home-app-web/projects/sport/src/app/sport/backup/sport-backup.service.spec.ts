import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ConfirmService, ToastService } from '@home-app/shell';
import { translationTesting } from '../../../testing/translation-testing';
import { SportLoadingService } from '../data/sport-loading.service';
import { SportBackupService } from './sport-backup.service';

describe('SportBackupService', () => {
  let sportBackupService: SportBackupService;
  let confirmService: ConfirmService;
  let backend: HttpTestingController;
  const file = new Blob(['backup']);

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [translationTesting],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    sportBackupService = TestBed.inject(SportBackupService);
    confirmService = TestBed.inject(ConfirmService);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => backend.verify());

  function shownToast(): string | undefined {
    return TestBed.inject(ToastService).current()?.messageKey;
  }

  function inspect(): void {
    sportBackupService.restore(file);
    backend.expectOne('/api/sport/backup/summary').flush({
      createdAt: '2026-12-11T12:30:00',
      swims: 3,
      weights: 1,
      bloodPressures: 12,
      exercises: 4,
      plans: 1,
      workouts: 2,
      routes: 0,
      trips: 0,
      cruises: 0,
    });
  }

  it('asks before loading and tells what the file contains', () => {
    sportBackupService.restore(file);
    expect(sportBackupService.work()).toBe('checking');
    backend.expectOne('/api/sport/backup/summary').flush({
      createdAt: '2026-12-11T12:30:00',
      swims: 3,
      weights: 1,
      bloodPressures: 12,
      exercises: 4,
      plans: 0,
      workouts: 2,
      routes: 1,
      trips: 3,
      cruises: 2,
    });

    const question = confirmService.current();
    expect(question?.params?.['date']).toBe('11 grudnia 2026, 12:30');
    expect(question?.params?.['contents']).toBe(
      '3 pływania, 2 rejsy, 3 wycieczki, 1 gotowa trasa, 2 treningi, 4 ćwiczenia, 1 pomiar wagi, 12 pomiarów ciśnienia',
    );
    expect(question?.params?.['current']).toBe('nic');
    expect(sportBackupService.busy()).toBe(false);
  });

  it('sends the file after the answer and loads everything again', () => {
    const load = vi.spyOn(TestBed.inject(SportLoadingService), 'load').mockReturnValue();
    inspect();

    confirmService.confirm();
    expect(sportBackupService.work()).toBe('restoring');
    const restoring = backend.expectOne('/api/sport/backup');
    expect(restoring.request.method).toBe('PUT');
    expect(restoring.request.body).toBe(file);
    restoring.flush(null);

    expect(load).toHaveBeenCalledOnce();
    expect(shownToast()).toBe('sport.backup.restored');
    expect(sportBackupService.busy()).toBe(false);
  });

  it('changes nothing when the answer is no', () => {
    inspect();

    confirmService.cancel();

    expect(confirmService.current()).toBeNull();
    expect(sportBackupService.busy()).toBe(false);
  });

  it('does not ask about a file that is not a backup', () => {
    sportBackupService.restore(file);
    backend
      .expectOne('/api/sport/backup/summary')
      .flush(
        { messageKey: 'sport.backup.format' },
        { status: 422, statusText: 'Unprocessable Content' },
      );

    expect(confirmService.current()).toBeNull();
    expect(shownToast()).toBe('sport.backup.format');
    expect(sportBackupService.busy()).toBe(false);
  });

  it('clears the previous message when new work starts', () => {
    TestBed.inject(ToastService).show({ messageKey: 'sport.backup.downloaded' });

    sportBackupService.restore(file);

    expect(shownToast()).toBeUndefined();
    backend.expectOne('/api/sport/backup/summary');
  });

  it('keeps working after a download that failed', () => {
    sportBackupService.download();
    expect(sportBackupService.work()).toBe('downloading');
    backend.expectOne('/api/sport/backup').error(new ProgressEvent('error'));

    expect(shownToast()).toBe('sport.error.offline');
    expect(sportBackupService.busy()).toBe(false);
  });
});
