import { TestBed } from '@angular/core/testing';
import { ConfirmQuestion, ConfirmService } from './confirm.service';

describe('ConfirmService', () => {
  let confirmService: ConfirmService;
  let onConfirm: ReturnType<typeof vi.fn<() => void>>;
  let question: ConfirmQuestion;

  beforeEach(() => {
    confirmService = TestBed.inject(ConfirmService);
    onConfirm = vi.fn<() => void>();
    question = {
      titleKey: 'books.discard.title',
      textKey: 'books.discard.text',
      cancelKey: 'books.discard.back',
      confirmKey: 'books.discard.ok',
      danger: true,
      onConfirm,
    };
  });

  it('runs the action only after confirming', () => {
    confirmService.ask(question);
    expect(confirmService.current()).toBe(question);
    expect(onConfirm).not.toHaveBeenCalled();

    confirmService.confirm();

    expect(onConfirm).toHaveBeenCalledTimes(1);
    expect(confirmService.current()).toBeNull();
  });

  it('drops the action when cancelled', () => {
    confirmService.ask(question);

    confirmService.cancel();
    confirmService.confirm();

    expect(onConfirm).not.toHaveBeenCalled();
  });
});
