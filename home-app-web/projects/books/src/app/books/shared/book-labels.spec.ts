import {
  hasPerson,
  reachableCopy,
  seriesPlaceText,
  seriesText,
  titleWithVolume,
} from './book-labels';

describe('book labels', () => {
  it('knows which copy states name a person', () => {
    expect(hasPerson('LENT_TO')).toBe(true);
    expect(hasPerson('BORROWED_FROM')).toBe(true);
    expect(hasPerson('RETURNED_TO_OWNER')).toBe(true);
    expect(hasPerson('ON_SHELF')).toBe(false);
    expect(hasPerson('WISHLIST')).toBe(false);
  });

  it('offers only the copy changes the library allows', () => {
    expect(reachableCopy('ON_SHELF')).toEqual(['ON_SHELF', 'LENT_TO']);
    expect(reachableCopy('LENT_TO')).toEqual(['LENT_TO', 'ON_SHELF']);
    expect(reachableCopy('BORROWED_FROM')).toEqual([
      'BORROWED_FROM',
      'RETURNED_TO_OWNER',
      'ON_SHELF',
    ]);
    expect(reachableCopy('WISHLIST')).toEqual(['WISHLIST', 'ON_SHELF', 'BORROWED_FROM']);
  });

  it('names the place in a series with its volume', () => {
    const translate = (key: string, params?: Record<string, unknown>) =>
      `${key.split('.').at(-1)}:${JSON.stringify(params)}`;

    expect(seriesText(undefined, translate)).toBe('');
    expect(seriesText({ series: { name: 'Wiedźmin', slot: 'PART', part: 2 } }, translate)).toBe(
      'PART:{"name":"Wiedźmin","part":2}',
    );
    expect(
      seriesText(
        {
          series: { name: 'Wiedźmin', slot: 'UNNUMBERED' },
          edition: { volumeNumber: 1, volumeCount: 2 },
        },
        translate,
      ),
    ).toBe('UNNUMBERED:{"name":"Wiedźmin"} · volume:{"number":1,"count":2}');
    expect(seriesText({ edition: { volumeNumber: 1, volumeCount: 2 } }, translate)).toBe(
      'volume:{"number":1,"count":2}',
    );
    expect(
      seriesPlaceText(
        {
          series: { name: 'Wiedźmin', slot: 'PART', part: 3 },
          edition: { volumeNumber: 2, volumeCount: 2 },
        },
        translate,
      ),
    ).toBe('PART:{"name":"Wiedźmin","part":3}');
  });

  it('puts the volume after the title as a roman numeral', () => {
    expect(titleWithVolume('Potop', 2)).toBe('Potop II');
    expect(titleWithVolume('Potop', '14')).toBe('Potop XIV');
    expect(titleWithVolume('Lalka', undefined)).toBe('Lalka');
  });

  it('puts the volume before the number of a duplicated copy', () => {
    expect(titleWithVolume('Dziedzictwo (1)', 1)).toBe('Dziedzictwo I (1)');
    expect(titleWithVolume('Dziedzictwo (12)', '3')).toBe('Dziedzictwo III (12)');
    expect(titleWithVolume('Dziedzictwo (1)', undefined)).toBe('Dziedzictwo (1)');
    expect(titleWithVolume('Rok (wydanie drugie)', 2)).toBe('Rok (wydanie drugie) II');
  });
});
