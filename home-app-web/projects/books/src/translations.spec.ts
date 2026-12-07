import en from '../public/i18n/en.json';
import pl from '../public/i18n/pl.json';

function keysOf(translation: object, prefix = ''): string[] {
  return Object.entries(translation).flatMap(([key, value]) =>
    typeof value === 'object' && value !== null
      ? keysOf(value as object, `${prefix}${key}.`)
      : [`${prefix}${key}`],
  );
}

function textsOf(translation: object): unknown[] {
  return Object.values(translation).flatMap((value) =>
    typeof value === 'object' && value !== null ? textsOf(value as object) : [value],
  );
}

describe('translations', () => {
  it('have the same keys in Polish and English', () => {
    expect(keysOf(en).sort()).toEqual(keysOf(pl).sort());
  });

  it('have a non-empty text for every key', () => {
    const texts = [...textsOf(pl), ...textsOf(en)];

    expect(texts.length).toBeGreaterThan(0);
    texts.forEach((text) => expect(typeof text === 'string' && text.trim().length > 0).toBe(true));
  });
});
