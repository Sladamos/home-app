import { TestBed } from '@angular/core/testing';
import { flatNamed } from '../data/flat-testing';
import { FlatDraftService } from './flat-draft.service';

describe('FlatDraftService', () => {
  const service = () => TestBed.inject(FlatDraftService);

  it('starts a new flat without zeros in the fields', () => {
    const draft = service().draftOf(null);

    expect(draft.rent).toBe('');
    expect(draft.size).toBe('');
    expect(draft.impressions).toEqual({ bright: 3, quiet: 3, kitchen: 3 });
  });

  it('brings a flat back unchanged', () => {
    const flat = flatNamed('Kwiatowa', {
      visitAt: '2026-12-28T11:00:00',
      notes: 'Klucz u sąsiada',
    });
    const draft = service().draftOf(flat);

    const request = service().requestOf(draft, flat);

    expect(request).toEqual({
      name: 'Kwiatowa',
      link: '',
      contact: '',
      notes: 'Klucz u sąsiada',
      costs: flat.costs,
      facts: flat.facts,
      amenities: flat.amenities,
      impressions: flat.impressions,
      status: 'SEEN',
      visitAt: '2026-12-28T11:00:00',
    });
  });

  it('takes empty costs as zero and leaves out unknown facts', () => {
    const draft = { ...service().draftOf(null), name: '  Długa 7 ' };

    const request = service().requestOf(draft, null);

    expect(request.name).toBe('Długa 7');
    expect(request.costs).toEqual({
      rent: 0,
      administration: 0,
      utilities: 0,
      deposit: 0,
      commission: 0,
    });
    expect(request.facts).toEqual({});
    expect(request.status).toBe('NEW');
    expect(request.visitAt).toBeUndefined();
  });

  it.each([
    ['www.otodom.pl/oferta/7', 'https://www.otodom.pl/oferta/7'],
    [' http://olx.pl/7 ', 'http://olx.pl/7'],
    ['', ''],
  ])('makes a web address out of "%s"', (link, address) => {
    const draft = { ...service().draftOf(null), name: 'Długa', link };

    expect(service().requestOf(draft, null).link).toBe(address);
  });

  it('reads a decimal comma', () => {
    const draft = { ...service().draftOf(null), name: 'Długa', size: '48,5' };

    expect(service().requestOf(draft, null).facts?.size).toBe(48.5);
  });

  it('arranges a visit when a date is chosen, at noon unless the hour is given', () => {
    const draft = { ...service().draftOf(null), name: 'Długa', visitDate: '2026-12-28' };

    const request = service().requestOf(draft, null);

    expect(request.status).toBe('VISIT');
    expect(request.visitAt).toBe('2026-12-28T12:00:00');
  });

  it('keeps the status of a flat already seen when its visit moves', () => {
    const seen = flatNamed('Kwiatowa');
    const draft = { ...service().draftOf(seen), visitDate: '2026-12-29', visitTime: '17:30' };

    const request = service().requestOf(draft, seen);

    expect(request.status).toBe('SEEN');
    expect(request.visitAt).toBe('2026-12-29T17:30:00');
  });

  it.each([
    [{ name: ' ' }, { name: 'flat.validation.name' }],
    [{ name: 'A', rent: 'dużo' }, { rent: 'flat.form.wrongNumber' }],
    [{ name: 'A', floor: '2,5' }, { floor: 'flat.form.wrongNumber' }],
    [{ name: 'A', rent: '-5' }, { rent: 'flat.form.wrongNumber' }],
    [{ name: 'A', size: '48,5', floor: '0' }, {}],
  ])('finds problems in %o', (change, problems) => {
    expect(service().problemsOf({ ...service().draftOf(null), ...change })).toEqual(problems);
  });
});
