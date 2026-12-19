import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ToastService } from '@home-app/shell';
import { ReminderSettingsService } from './reminder-settings.service';

const SETTINGS = '/api/organizer/settings';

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
      { reminderHour: '07:00', desktopNotices: true },
      { reminderHour: '07:30', desktopNotices: true },
      { reminderHour: '07:30', desktopNotices: false },
    ]) {
      const request = backend.expectOne(SETTINGS);
      expect(request.request.body).toEqual(body);
      request.flush({ ...body, reminderHour: `${body.reminderHour}:00` });
    }
    expect(reminderSettingsService.shown()).toEqual({
      reminderHour: '07:30',
      desktopNotices: false,
    });
  });

  it('shows what is really stored when a change was not saved, and can try again', () => {
    reminderSettingsService.change({ desktopNotices: false });
    expect(reminderSettingsService.shown().desktopNotices).toBe(false);
    backend.expectOne(SETTINGS).error(new ProgressEvent('error'));

    expect(reminderSettingsService.shown().desktopNotices).toBe(true);
    expect(TestBed.inject(ToastService).current()?.messageKey).toBe('organizer.error.offline');

    reminderSettingsService.change({ desktopNotices: false });
    backend.expectOne(SETTINGS).flush({ reminderHour: '08:00:00', desktopNotices: false });
    expect(reminderSettingsService.shown().desktopNotices).toBe(false);
  });
});
