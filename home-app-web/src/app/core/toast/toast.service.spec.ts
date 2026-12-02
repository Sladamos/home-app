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

  it('gives a newer message the full time again', () => {
    toastService.show({ messageKey: 'first' });
    vi.advanceTimersByTime(4000);

    toastService.show({ messageKey: 'second' });
    vi.advanceTimersByTime(4000);

    expect(toastService.current()?.messageKey).toBe('second');
  });
});
