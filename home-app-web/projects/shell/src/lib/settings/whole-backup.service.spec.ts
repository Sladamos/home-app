import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { MemoryStorage } from '../../testing/memory-storage';
import { translationTesting } from '../../testing/translation-testing';
import { APP_STORAGE, BROWSER_LANGUAGES } from '../core/browser-tokens';
import { LanguageService } from '../core/i18n/language.service';
import { ToastService } from '../core/toast/toast.service';
import { CURRENT_MODULE } from '../modules/home-app-module';
import { WholeBackupService } from './whole-backup.service';

describe('WholeBackupService', () => {
  let wholeBackupService: WholeBackupService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [translationTesting],
      providers: [
        { provide: APP_STORAGE, useValue: new MemoryStorage() },
        { provide: BROWSER_LANGUAGES, useValue: ['pl-PL'] },
        {
          provide: CURRENT_MODULE,
          useValue: { id: 'finance', names: { pl: 'Finanse', en: 'Finance' } },
        },
        provideHttpClient(),
        provideHttpClientTesting(),
      ],
    });
    TestBed.inject(LanguageService).start().subscribe();
    wholeBackupService = TestBed.inject(WholeBackupService);
    http = TestBed.inject(HttpTestingController);
  });

  function fail(body: string): void {
    http
      .expectOne('/api/core/backup')
      .flush(new Blob([body]), { status: 503, statusText: 'Service Unavailable' });
  }

  it('says which module stopped the backup', async () => {
    wholeBackupService.download();
    expect(wholeBackupService.busy()).toBe(true);
    fail('{"moduleId":"finance","messageKey":"settings.backup.outdated"}');
    await vi.waitFor(() => expect(wholeBackupService.busy()).toBe(false));

    const toast = TestBed.inject(ToastService).current();
    expect(toast?.messageKey).toBe('settings.backup.outdated');
    expect(toast?.params['module']).toBe('Finanse');
  });

  it('can be tried again after an answer that explains nothing', async () => {
    wholeBackupService.download();
    fail('not json');
    await vi.waitFor(() => expect(wholeBackupService.busy()).toBe(false));

    expect(TestBed.inject(ToastService).current()?.messageKey).toBe('settings.backup.offline');
  });
});
