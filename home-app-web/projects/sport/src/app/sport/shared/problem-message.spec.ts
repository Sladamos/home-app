import { OFFLINE_PROBLEM, UNEXPECTED_PROBLEM, messageKeyOf } from './problem-message';

describe('sport problem message', () => {
  it('uses the key sent by the sport backend', () => {
    const problem = { status: 422, error: { messageKey: 'sport.entry.inTrash' } };

    expect(messageKeyOf(problem)).toBe('sport.entry.inTrash');
  });

  it('tells when the app does not answer', () => {
    expect(messageKeyOf({ status: 0 })).toBe(OFFLINE_PROBLEM);
  });

  it.each([null, 'text', { status: 500 }, { status: 400, error: { messageKey: 'book.notFound' } }])(
    'falls back to a general text for %o',
    (problem) => {
      expect(messageKeyOf(problem)).toBe(UNEXPECTED_PROBLEM);
    },
  );
});
