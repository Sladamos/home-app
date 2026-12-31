import { TestBed } from '@angular/core/testing';
import { translationTesting } from '../../../testing/translation-testing';
import { Cost } from '../data/trips-models';
import { CostDraftService } from './cost-draft.service';

const COST: Cost = {
  id: 'cost-1',
  name: 'Bilety',
  amount: 12_000,
  currency: 'EUR',
  rate: 4.25,
  rateOn: '2027-05-01',
  grosze: 51_000,
  paidBy: 'owner',
  version: 5,
};

describe('CostDraftService', () => {
  let service: CostDraftService;

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [translationTesting] });
    service = TestBed.inject(CostDraftService);
  });

  const openedAt = (shown: Cost) => ({ draft: service.draftOf(shown), version: shown.version });

  it('starts in złoty paid by nobody yet', () => {
    expect(service.empty()).toEqual({
      name: '',
      amount: '',
      currency: 'PLN',
      rate: '',
      paidBy: '',
    });
  });

  it('asks for a name, an amount above zero and a three letter currency', () => {
    const draft = { ...service.empty(), amount: '0', currency: 'EURO' };

    expect(service.errorsOf(draft)).toEqual({
      name: 'trips.validation.name',
      amount: 'trips.validation.amount',
      currency: 'trips.validation.currency',
    });
  });

  it('takes a typed currency in small letters', () => {
    const draft = { ...service.empty(), name: 'Kolacja', amount: '35,5', currency: ' usd ' };

    expect(service.errorsOf(draft)).toEqual({});
    expect(service.putOf(draft, 'trip-1')).toEqual({
      tripId: 'trip-1',
      name: 'Kolacja',
      amount: 3550,
      currency: 'USD',
      rate: undefined,
      paidBy: undefined,
    });
  });

  it('sends a typed rate only for a foreign currency', () => {
    const draft = { ...service.empty(), name: 'Taxi', amount: '10', rate: '4,1' };

    expect(service.putOf(draft, 'trip-1').rate).toBeUndefined();
    expect(service.putOf({ ...draft, currency: 'EUR' }, 'trip-1').rate).toBe(4.1);
    expect(service.errorsOf({ ...draft, currency: 'EUR', rate: '0' }).rate).toBe(
      'trips.validation.rate',
    );
  });

  it('counts the cost in grosze with a rate', () => {
    const draft = { ...service.empty(), amount: '12,30' };

    expect(service.groszeOf(draft, 4.25)).toBe(5228);
  });

  it('clears the payer and keeps the rate when only the name changes', () => {
    const draft = { ...service.draftOf(COST), name: 'Bilety do muzeum', paidBy: '' };

    expect(service.patchOf(draft, openedAt(COST))).toEqual({
      version: 5,
      name: 'Bilety do muzeum',
      paidBy: '',
    });
  });
  it('sends only what was typed, against the newest version, when somebody changed the cost meanwhile', () => {
    const opened = {
      draft: service.draftOf({ ...COST, amount: 9_000, currency: 'USD' }),
      version: 8,
    };
    const draft = { ...opened.draft, name: 'Bilety do muzeum' };

    expect(service.patchOf(draft, opened)).toEqual({ version: 8, name: 'Bilety do muzeum' });
  });

  it('sends a typed rate even when it equals the one saved before', () => {
    const opened = { draft: service.draftOf(COST), version: 5 };
    const draft = { ...opened.draft, rate: '4,25' };

    expect(service.patchOf(draft, opened)).toEqual({ version: 5, rate: 4.25 });
  });
});
