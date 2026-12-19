import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ClockService, ToastService } from '@home-app/shell';
import { translationTesting } from '../../../testing/translation-testing';
import { PhoneTaskService } from './phone-task.service';

const API = '/api/organizer';

describe('PhoneTaskService', () => {
  let phoneTaskService: PhoneTaskService;
  let toastService: ToastService;
  let backend: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [translationTesting],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: ClockService, useValue: { today: () => '2026-12-18' } },
      ],
    });
    phoneTaskService = TestBed.inject(PhoneTaskService);
    toastService = TestBed.inject(ToastService);
    backend = TestBed.inject(HttpTestingController);
  });

  function receive(...texts: readonly string[]): void {
    phoneTaskService.check();
    const sent = texts.map((text) => ({
      id: text,
      text,
      description: '',
      writtenAt: '2026-12-15T17:30:12.345',
    }));
    backend.expectOne(`${API}/phone-tasks`).flush(sent);
  }

  function waitingTexts(): readonly string[] {
    return phoneTaskService.waiting().map(({ text }) => text);
  }

  function answerSavingOf(id: string): void {
    backend.expectOne({ method: 'PUT', url: `${API}/tasks/${id}` }).flush(null);
    backend.expectOne(`${API}/tasks`).flush([]);
    backend.expectOne(`${API}/completions`).flush([]);
    backend.expectOne(`${API}/trash`).flush([]);
  }

  it('reads days and hours from the moment when the phone wrote the sentence', () => {
    receive('jutro 18 odebrać paczkę', 'o 17 telefon', 'o 18 telefon');

    const plans = phoneTaskService.waiting().map(({ plan }) => plan);
    expect(plans.map(({ due }) => due)).toEqual([
      { date: '2026-12-16', time: '18:00' },
      { date: '2026-12-16', time: '17:00' },
      { date: '2026-12-15', time: '18:00' },
    ]);
    expect(plans[0]).toMatchObject({ id: 'jutro 18 odebrać paczkę', title: 'Odebrać paczkę' });
  });

  it('does not call a sentence without a title ready', () => {
    receive('jutro', 'kupić żarówki');

    expect(phoneTaskService.ready().map(({ text }) => text)).toEqual(['kupić żarówki']);
  });

  it('keeps the whole sentence in the description when it is too long for a title', () => {
    const long = `kupić ${'x'.repeat(250)}`;
    receive(long, 'kupić żarówki');

    const [first, second] = phoneTaskService.waiting().map(({ plan }) => plan);
    expect(first.title).toHaveLength(200);
    expect(first.description).toBe(long);
    expect(second.description).toBe('');
  });

  it('gives the task the description written on the phone', () => {
    const long = `kupić ${'x'.repeat(250)}`;
    const writtenAt = '2026-12-15T17:30:12.345';
    phoneTaskService.check();
    backend.expectOne(`${API}/phone-tasks`).flush([
      { id: '1', text: 'paczka', description: 'Kod 1234', writtenAt },
      { id: '2', text: long, description: 'Kod 1234', writtenAt },
    ]);

    const descriptions = phoneTaskService.waiting().map(({ plan }) => plan.description);
    expect(descriptions).toEqual(['Kod 1234', `${long}\n\nKod 1234`]);
  });

  it('saves every ready sentence under the id given by the phone', () => {
    receive('paczka', 'jutro', 'żarówki');

    phoneTaskService.approve(phoneTaskService.ready());
    answerSavingOf('paczka');
    answerSavingOf('żarówki');

    expect(waitingTexts()).toEqual(['jutro']);
    expect(toastService.current()?.messageKey).toBe('organizer.phone.approved');
  });

  it('keeps the sentences that could not be saved', () => {
    receive('paczka', 'żarówki');

    phoneTaskService.approve(phoneTaskService.ready());
    answerSavingOf('paczka');
    backend.expectOne(`${API}/tasks/żarówki`).flush('', { status: 500, statusText: 'Error' });

    expect(waitingTexts()).toEqual(['żarówki']);
  });

  it('brings a skipped sentence back with undo', () => {
    receive('paczka', 'żarówki');

    phoneTaskService.skip('paczka');
    expect(waitingTexts()).toEqual(['żarówki']);
    toastService.undo();

    expect(waitingTexts()).toEqual(['paczka', 'żarówki']);
    backend.verify();
  });

  it('removes a skipped sentence once undo is gone', () => {
    receive('paczka');

    phoneTaskService.skip('paczka');
    toastService.dismiss();
    backend.expectOne({ method: 'DELETE', url: `${API}/phone-tasks/paczka` }).flush(null);

    expect(waitingTexts()).toEqual([]);
  });

  it('shows a skipped sentence again when it could not be removed', () => {
    receive('paczka');

    phoneTaskService.skip('paczka');
    toastService.dismiss();
    backend
      .expectOne({ method: 'DELETE', url: `${API}/phone-tasks/paczka` })
      .flush('', { status: 500, statusText: 'Error' });

    expect(waitingTexts()).toEqual(['paczka']);
  });

  it('keeps the list when the computer cannot read it', () => {
    receive('paczka');
    phoneTaskService.check();
    backend.expectOne(`${API}/phone-tasks`).flush('', { status: 500, statusText: 'Error' });

    expect(waitingTexts()).toEqual(['paczka']);
  });
});
