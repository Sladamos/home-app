import { HttpErrorResponse } from '@angular/common/http';
import { OFFLINE_PROBLEM, UNEXPECTED_PROBLEM, messageKeyOf } from './problem-message';

describe('messageKeyOf', () => {
  it('uses the message key the backend sent', () => {
    const error = new HttpErrorResponse({
      status: 422,
      error: { messageKey: 'book.copy.lend.notOnShelf' },
    });

    expect(messageKeyOf(error)).toBe('book.copy.lend.notOnShelf');
  });

  it('says the server is unreachable when there is no response', () => {
    expect(messageKeyOf(new HttpErrorResponse({ status: 0 }))).toBe(OFFLINE_PROBLEM);
  });

  it('falls back to a general message for anything else', () => {
    expect(messageKeyOf(new HttpErrorResponse({ status: 500, error: 'boom' }))).toBe(
      UNEXPECTED_PROBLEM,
    );
    expect(messageKeyOf(new HttpErrorResponse({ status: 400, error: { messageKey: 'x' } }))).toBe(
      UNEXPECTED_PROBLEM,
    );
    expect(messageKeyOf(null)).toBe(UNEXPECTED_PROBLEM);
  });
});
