import { TestBed } from '@angular/core/testing';
import { ClockService } from '@home-app/shell';
import { WarrantyDraft, WarrantyDraftService } from './warranty-draft.service';
import { warrantyOf } from './warranty-testing';

describe('WarrantyDraftService', () => {
  let warrantyDraftService: WarrantyDraftService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [{ provide: ClockService, useValue: { today: () => '2026-12-18' } }],
    });
    warrantyDraftService = TestBed.inject(WarrantyDraftService);
  });

  function draft(change: Partial<WarrantyDraft> = {}): WarrantyDraft {
    return { ...warrantyDraftService.empty(), name: 'Pralka', ...change };
  }

  it('starts with two years from today and a reminder a month before', () => {
    const { boughtOn, validUntil, reminder } = warrantyDraftService.startOf(draft());

    expect(boughtOn).toBe('2026-12-18');
    expect(validUntil).toBe('2028-12-18');
    expect(reminder).toEqual({ count: 1, unit: 'MONTH' });
  });

  it('takes the name and the purchase from the equipment', () => {
    const start = { name: 'Pralka Bosch', boughtOn: '2025-07-14', equipmentId: 'washer' };
    const filled = warrantyDraftService.draftFrom(start);

    expect(filled).toMatchObject({ ...start, period: '2' });
    expect(warrantyDraftService.startOf(filled)).toMatchObject({
      validUntil: '2027-07-14',
      equipmentId: 'washer',
    });
  });

  it('asks for the end when the equipment has no day of purchase', () => {
    const start = { name: 'Grzejnik', boughtOn: '', equipmentId: 'heater' };

    expect(warrantyDraftService.draftFrom(start)).toMatchObject({ boughtOn: '', period: 'DATE' });
  });

  it.each([
    ['2024-02-29', '1', '2025-02-28'],
    ['2026-07-14', '3', '2029-07-14'],
    ['2026-07-14', '5', '2031-07-14'],
  ] as const)('counts the end from %s with %s years', (boughtOn, period, expected) => {
    expect(warrantyDraftService.validUntilOf(draft({ boughtOn, period }))).toBe(expected);
  });

  it.each([
    ['2027-07-14', '1'],
    ['2031-07-14', '5'],
    ['2030-07-14', 'DATE'],
  ])('shows an end on %s as %s', (validUntil, period) => {
    const warranty = warrantyOf('Pralka', validUntil, { boughtOn: '2026-07-14' });

    expect(warrantyDraftService.draftOf(warranty)).toMatchObject({ period, validUntil });
  });

  it.each([
    [null, 'NONE'],
    [{ before: { count: 1, unit: 'MONTH' }, day: '2030-06-14' }, 'MONTH'],
    [{ before: { count: 2, unit: 'WEEK' }, day: '2030-06-30' }, 'OTHER'],
  ] as const)(
    'changes nothing in a warranty that is only opened and saved (%#)',
    (reminder, kind) => {
      const warranty = warrantyOf('Pralka', '2030-07-14', {
        shop: 'x-kom',
        equipmentId: 'washer',
        reminder,
      });
      const opened = warrantyDraftService.draftOf(warranty);

      expect(opened.reminder).toBe(kind);
      expect(warrantyDraftService.startOf(opened)).toEqual({
        name: 'Pralka',
        shop: 'x-kom',
        equipmentId: 'washer',
        description: '',
        boughtOn: '',
        validUntil: '2030-07-14',
        reminder: reminder?.before ?? null,
      });
    },
  );

  it('keeps the counted end when the day of the purchase is taken away', () => {
    const changed = warrantyDraftService.withPurchaseDay(draft(), '');

    expect(changed).toMatchObject({ boughtOn: '', period: 'DATE', validUntil: '2028-12-18' });
  });

  it('starts another end from the counted one', () => {
    const changed = warrantyDraftService.withPeriod(draft({ period: '3' }), 'DATE');

    expect(changed).toMatchObject({ period: 'DATE', validUntil: '2029-12-18' });
  });

  it('asks for a name, an end after the purchase and a proper reminder', () => {
    expect(warrantyDraftService.errorsOf(draft())).toEqual({});
    expect(warrantyDraftService.errorsOf(draft({ name: ' ' })).name).toBe('organizer.error.name');
    expect(
      warrantyDraftService.errorsOf(draft({ period: 'DATE', validUntil: '' })).validUntil,
    ).toBe('organizer.error.date');
    expect(
      warrantyDraftService.errorsOf(draft({ period: 'DATE', validUntil: '2026-12-17' })).validUntil,
    ).toBe('organizer.validation.warrantyDates');
    const before = { count: '0', unit: 'DAY' } as const;
    expect(warrantyDraftService.errorsOf(draft({ reminder: 'OTHER', before })).reminder).toBe(
      'organizer.error.count',
    );
    expect(warrantyDraftService.errorsOf(draft({ reminder: 'NONE', before }))).toEqual({});
  });
});
