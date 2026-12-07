import { Translation } from '@jsverse/transloco';

export function mergedTranslation(shared: Translation, own: Translation): Translation {
  const merged: Translation = { ...shared };
  for (const [key, value] of Object.entries(own)) {
    const sharedValue = merged[key];
    merged[key] =
      isNested(sharedValue) && isNested(value) ? mergedTranslation(sharedValue, value) : value;
  }
  return merged;
}

function isNested(value: unknown): value is Translation {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}
