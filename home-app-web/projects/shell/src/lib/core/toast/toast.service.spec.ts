import { TestBed } from '@angular/core/testing';
import { ToastService } from './toast.service';

describe('ToastService', () => {
  let toastService: ToastService;

  beforeEach(() => {
    vi.useFakeTimers();
    toastService = TestBed.inject(ToastService);
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  it('shows a message and hides it after five seconds', () => {
    toastService.show({ messageKey: 'books.toast.added', params: { title: 'Dune' } });

    expect(toastService.current()).toEqual({
      messageKey: 'books.toast.added',
      params: { title: 'Dune' },
      undo: null,
      gone: null,
    });
    vi.advanceTimersByTime(4999);
    expect(toastService.current()).not.toBeNull();
    vi.advanceTimersByTime(1);
    expect(toastService.current()).toBeNull();
  });

  it('runs the undo once and hides the message', () => {
    const undo = vi.fn();
    toastService.show({ messageKey: 'books.toast.trashed', undo });

    toastService.undo();
    toastService.undo();

    expect(undo).toHaveBeenCalledTimes(1);
    expect(toastService.current()).toBeNull();
  });

  it('tells that the undo is no longer possible when the message hides or gives way to another', () => {
    const firstGone = vi.fn();
    const secondGone = vi.fn();
    toastService.show({ messageKey: 'first', undo: vi.fn(), gone: firstGone });

    toastService.show({ messageKey: 'second', undo: vi.fn(), gone: secondGone });
    expect(firstGone).toHaveBeenCalledTimes(1);
    expect(secondGone).not.toHaveBeenCalled();

    vi.advanceTimersByTime(5000);
    expect(secondGone).toHaveBeenCalledTimes(1);
  });

  it('does not tell that the undo is gone when it was used', () => {
    const gone = vi.fn();
    toastService.show({ messageKey: 'first', undo: vi.fn(), gone });

    toastService.undo();
    vi.advanceTimersByTime(5000);

    expect(gone).not.toHaveBeenCalled();
  });

  it('gives a newer message the full time again', () => {
    toastService.show({ messageKey: 'first' });
    vi.advanceTimersByTime(4000);

    toastService.show({ messageKey: 'second' });
    vi.advanceTimersByTime(4000);

    expect(toastService.current()?.messageKey).toBe('second');
  });
});
