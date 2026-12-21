import { TestBed } from '@angular/core/testing';
import { ConfirmService, ToastService } from '@home-app/shell';
import { Subject } from 'rxjs';
import { FlatService } from '../data/flat.service';
import { flatNamed } from '../data/flat-testing';
import { FlatNotesService } from './flat-notes.service';

const FLAT = flatNamed('Kwiatowa', { notes: 'Klucz u sąsiada' });

describe('FlatNotesService', () => {
  const ask = vi.fn();
  const changeNotes = vi.fn();
  let answer: Subject<unknown>;
  let flatNotesService: FlatNotesService;

  beforeEach(() => {
    vi.useFakeTimers();
    ask.mockClear();
    changeNotes.mockReset().mockImplementation(() => (answer = new Subject()));
    TestBed.configureTestingModule({
      providers: [
        { provide: FlatService, useValue: { changeNotes } },
        { provide: ToastService, useValue: { show: vi.fn() } },
        { provide: ConfirmService, useValue: { ask } },
      ],
    });
    flatNotesService = TestBed.inject(FlatNotesService);
  });

  afterEach(() => vi.useRealTimers());

  const finish = () => {
    answer.next(null);
    answer.complete();
  };

  it('keeps notes by itself after a moment', () => {
    expect(flatNotesService.textOf(FLAT)).toBe('Klucz u sąsiada');
    flatNotesService.write(FLAT, 'Klucz u portiera');
    expect(flatNotesService.textOf(FLAT)).toBe('Klucz u portiera');

    vi.advanceTimersByTime(1000);

    expect(changeNotes).toHaveBeenCalledWith('kwiatowa', 'Klucz u portiera');
    finish();
    expect(flatNotesService.changed()).toBe(false);
  });

  it('keeps what was written while saving', () => {
    flatNotesService.write(FLAT, 'Klucz');
    vi.advanceTimersByTime(1000);
    flatNotesService.write(FLAT, 'Klucz u portiera');
    finish();
    expect(flatNotesService.changed()).toBe(true);

    vi.advanceTimersByTime(1000);

    expect(changeNotes).toHaveBeenLastCalledWith('kwiatowa', 'Klucz u portiera');
  });

  it('saves before leaving without asking', async () => {
    flatNotesService.write(FLAT, 'Klucz');
    const leaving = flatNotesService.mayLeave();
    finish();

    expect(await leaving).toBe(true);
    expect(ask).not.toHaveBeenCalled();
  });

  it('asks before losing notes that cannot be saved', async () => {
    flatNotesService.write(FLAT, 'Klucz');
    const leaving = flatNotesService.mayLeave();
    answer.error({ status: 503 });
    await vi.advanceTimersByTimeAsync(0);

    expect(ask).toHaveBeenCalledOnce();
    ask.mock.calls[0][0].onCancel();
    expect(await leaving).toBe(false);
    expect(flatNotesService.textOf(FLAT)).toBe('Klucz');
  });
});
