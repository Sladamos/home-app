import { TestBed } from '@angular/core/testing';
import { Flat, Requirement } from '../data/flat-models';
import { FlatService } from '../data/flat.service';
import { flatNamed, requirementOf } from '../data/flat-testing';
import { FlatScoreService } from './flat-score.service';

describe('FlatScoreService', () => {
  let requirements: readonly Requirement[];

  beforeEach(() => {
    requirements = [];
    TestBed.configureTestingModule({
      providers: [{ provide: FlatService, useValue: { requirements: () => requirements } }],
    });
  });

  const score = (flat: Flat) => TestBed.inject(FlatScoreService).scoreOf(flat);
  const broken = (flat: Flat) => TestBed.inject(FlatScoreService).brokenOf(flat);

  it('counts what one month really costs', () => {
    expect(TestBed.inject(FlatScoreService).monthlyCost(flatNamed('Kwiatowa'))).toBe(3280);
  });

  it('counts everything paid at the start', () => {
    const costs = {
      rent: 3000,
      administration: 500,
      utilities: 300,
      deposit: 4000,
      commission: 1500,
    };

    expect(TestBed.inject(FlatScoreService).startCost(flatNamed('Ogrodowa', { costs }))).toBe(9300);
  });

  it('weighs the criteria', () => {
    requirements = [requirementOf('PETS', { weight: 3 }), requirementOf('BALCONY', { weight: 1 })];

    expect(score(flatNamed('Kwiatowa'))).toBe(75);
  });

  it('gives nothing when nothing matters', () => {
    requirements = [requirementOf('PETS', { weight: 0 })];

    expect(score(flatNamed('Kwiatowa'))).toBe(0);
  });

  it('leaves out what is not known yet', () => {
    requirements = [requirementOf('PETS'), requirementOf('SIZE', { limit: 45, weight: 5 })];

    expect(score(flatNamed('Lipowa', { facts: {} }))).toBe(100);
  });

  it('prefers a flat cheaper than the limit to one just within it', () => {
    requirements = [requirementOf('COST', { limit: 3400 })];
    const cheap = flatNamed('Długa', {
      costs: { rent: 1900, administration: 200, utilities: 100, deposit: 0, commission: 0 },
    });

    expect(score(cheap)).toBeGreaterThan(score(flatNamed('Kwiatowa')));
  });

  it.each([
    ['COST', 3280, false],
    ['COST', 3279, true],
    ['COMMUTE', 22, false],
    ['COMMUTE', 21, true],
    ['SIZE', 48, false],
    ['SIZE', 49, true],
  ] as const)('breaks a required limit only beyond it: %s %d', (criterion, limit, isBroken) => {
    requirements = [requirementOf(criterion, { limit, required: true })];

    expect(broken(flatNamed('Kwiatowa'))).toEqual(isBroken ? [criterion] : []);
  });

  it('does not break a requirement when the value is not known', () => {
    requirements = [requirementOf('COMMUTE', { limit: 10, required: true })];

    expect(broken(flatNamed('Lipowa', { facts: {} }))).toEqual([]);
  });

  it('breaks a required amenity that is missing', () => {
    requirements = [requirementOf('BALCONY', { required: true })];

    expect(broken(flatNamed('Kwiatowa'))).toEqual(['BALCONY']);
  });

  it('needs no lift on low floors', () => {
    requirements = [requirementOf('LIFT', { required: true })];
    const low = flatNamed('Lipowa', { amenities: [], facts: { floor: 2 } });
    const high = flatNamed('Długa', { amenities: [], facts: { floor: 3 } });

    expect(broken(low)).toEqual([]);
    expect(broken(high)).toEqual(['LIFT']);
  });

  it('puts flats that break a requirement last, whatever their score', () => {
    requirements = [requirementOf('PETS', { required: true, weight: 1 }), requirementOf('BRIGHT')];
    const bright = flatNamed('Parkowa', { amenities: [] });
    const dark = flatNamed('Długa', { impressions: { bright: 2, quiet: 3, kitchen: 3 } });

    const ranked = TestBed.inject(FlatScoreService).ranked([bright, dark]);

    expect(ranked.map(({ name }) => name)).toEqual(['Długa', 'Parkowa']);
  });
});
