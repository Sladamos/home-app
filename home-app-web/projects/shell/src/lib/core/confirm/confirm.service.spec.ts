import { TestBed } from '@angular/core/testing';
import { ConfirmQuestion, ConfirmService } from './confirm.service';

describe('ConfirmService', () => {
  let confirmService: ConfirmService;
  let onConfirm: ReturnType<typeof vi.fn<(checkedOptions: ReadonlySet<string>) => void>>;
  let question: ConfirmQuestion;

  beforeEach(() => {
    confirmService = TestBed.inject(ConfirmService);
    onConfirm = vi.fn<(checkedOptions: ReadonlySet<string>) => void>();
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

  it('tells the asker that the user stayed', () => {
    const onCancel = vi.fn<() => void>();
    confirmService.ask({ ...question, onCancel });

    confirmService.cancel();

    expect(onCancel).toHaveBeenCalledTimes(1);
    expect(onConfirm).not.toHaveBeenCalled();
    expect(confirmService.current()).toBeNull();
  });

  it('tells the action which options were left checked', () => {
    confirmService.ask({
      ...question,
      options: [
        { id: 'first', labelKey: 'books.backup.confirm.findIsbn', checked: true },
        { id: 'second', labelKey: 'books.backup.confirm.lookUp', checked: false },
      ],
    });
    expect(confirmService.checkedOptions()).toEqual(new Set(['first']));

    confirmService.toggleOption('first');
    confirmService.toggleOption('second');
    confirmService.confirm();

    expect(onConfirm).toHaveBeenCalledWith(new Set(['second']));
  });

  it('drops the action when cancelled', () => {
    confirmService.ask(question);

    confirmService.cancel();
    confirmService.confirm();

    expect(onConfirm).not.toHaveBeenCalled();
  });
});
