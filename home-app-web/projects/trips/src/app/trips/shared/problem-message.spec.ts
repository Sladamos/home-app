import { OFFLINE_PROBLEM, UNEXPECTED_PROBLEM, isOffline, messageKeyOf } from './problem-message';

describe('trips problem message', () => {
  it('uses the key sent by the trips backend', () => {
    const problem = { status: 409, error: { messageKey: 'trips.conflict' } };

    expect(messageKeyOf(problem)).toBe('trips.conflict');
  });

  it('tells when the app does not answer', () => {
    expect(messageKeyOf({ status: 0 })).toBe(OFFLINE_PROBLEM);
  });

  it('knows that both the app and the database of trips can be unreachable', () => {
    expect(isOffline({ status: 0 })).toBe(true);
    expect(isOffline({ status: 503, error: { messageKey: 'trips.offline' } })).toBe(true);
    expect(isOffline({ status: 503, error: { messageKey: 'trips.rates.unavailable' } })).toBe(
      false,
    );
  });

  it.each([
    null,
    'text',
    { status: 500 },
    { status: 400, error: { messageKey: 'sport.notFound' } },
  ])('falls back to a general text for %o', (problem) => {
    expect(messageKeyOf(problem)).toBe(UNEXPECTED_PROBLEM);
  });
});
