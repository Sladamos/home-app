export const UNEXPECTED_PROBLEM = 'trips.error.unexpected';
export const OFFLINE_PROBLEM = 'trips.error.offline';
export const CONFLICT_PROBLEM = 'trips.conflict';

interface HttpProblem {
  readonly status?: unknown;
  readonly error?: { readonly messageKey?: unknown } | null;
}

export function messageKeyOf(error: unknown): string {
  const problem: HttpProblem = typeof error === 'object' && error !== null ? error : {};
  if (problem.status === 0) {
    return OFFLINE_PROBLEM;
  }
  const messageKey = problem.error?.messageKey;
  return typeof messageKey === 'string' && messageKey.startsWith('trips.')
    ? messageKey
    : UNEXPECTED_PROBLEM;
}

export function isOffline(error: unknown): boolean {
  const key = messageKeyOf(error);
  return key === OFFLINE_PROBLEM || key === 'trips.offline';
}
