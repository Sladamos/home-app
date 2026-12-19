import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ToastService } from '@home-app/shell';
import { ReminderSettingsService } from './reminder-settings.service';

const SETTINGS = '/api/organizer/settings';
const quietHours = { on: true, from: '22:00', to: '08:00' };

describe('ReminderSettingsService', () => {
  let reminderSettingsService: ReminderSettingsService;
  let backend: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    reminderSettingsService = TestBed.inject(ReminderSettingsService);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => backend.verify());

  it('saves quick changes one after another and loses none', () => {
    reminderSettingsService.change({ reminderHour: '07:00' });
    reminderSettingsService.change({ reminderHour: '07:30' });
    reminderSettingsService.change({ desktopNotices: false });

    for (const body of [
      { reminderHour: '07:00', desktopNotices: true, quietHours },
      { reminderHour: '07:30', desktopNotices: true, quietHours },
      { reminderHour: '07:30', desktopNotices: false, quietHours },
    ]) {
      const request = backend.expectOne(SETTINGS);
      expect(request.request.body).toEqual(body);
      request.flush({ ...body, reminderHour: `${body.reminderHour}:00` });
    }
    expect(reminderSettingsService.shown()).toEqual({
      reminderHour: '07:30',
      desktopNotices: false,
      quietHours,
    });
  });

  it('shows what is really stored when a change was not saved, and can try again', () => {
    reminderSettingsService.change({ desktopNotices: false });
    expect(reminderSettingsService.shown().desktopNotices).toBe(false);
    backend.expectOne(SETTINGS).error(new ProgressEvent('error'));

    expect(reminderSettingsService.shown().desktopNotices).toBe(true);
    expect(TestBed.inject(ToastService).current()?.messageKey).toBe('organizer.error.offline');

    reminderSettingsService.change({ desktopNotices: false });
    backend
      .expectOne(SETTINGS)
      .flush({ reminderHour: '08:00:00', desktopNotices: false, quietHours });
    expect(reminderSettingsService.shown().desktopNotices).toBe(false);
  });

  it('changes one end of the quiet hours and keeps the rest', () => {
    reminderSettingsService.changeQuietHours({ from: '23:00' });
    reminderSettingsService.changeQuietHours({ on: false });

    backend.expectOne(SETTINGS).flush({
      reminderHour: '08:00:00',
      desktopNotices: true,
      quietHours: { ...quietHours, from: '23:00:00' },
    });
    const request = backend.expectOne(SETTINGS);
    expect(request.request.body.quietHours).toEqual({ on: false, from: '23:00', to: '08:00' });
    request.flush(request.request.body);
  });
});
