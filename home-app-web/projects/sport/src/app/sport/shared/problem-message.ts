export const UNEXPECTED_PROBLEM = 'sport.error.unexpected';
export const OFFLINE_PROBLEM = 'sport.error.offline';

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
  return typeof messageKey === 'string' && messageKey.startsWith('sport.')
    ? messageKey
    : UNEXPECTED_PROBLEM;
}
