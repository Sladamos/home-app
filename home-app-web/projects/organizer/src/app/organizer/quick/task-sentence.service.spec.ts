import { TestBed } from '@angular/core/testing';
import { SentenceMoment, TaskSentence, TaskSentenceService } from './task-sentence.service';

const THURSDAY: SentenceMoment = { day: '2026-12-17', time: '10:00' };
const ON_THE_DAY = { before: { count: 0, unit: 'DAY' }, every: null };

describe('TaskSentenceService', () => {
  let taskSentenceService: TaskSentenceService;

  beforeEach(() => {
    taskSentenceService = TestBed.inject(TaskSentenceService);
  });

  function read(text: string): TaskSentence {
    return taskSentenceService.read(text, THURSDAY);
  }

  function summaryOf(text: string): string {
    const { title, due } = read(text);
    return `${title} | ${due ? `${due.date} ${due.time}`.trim() : 'none'}`;
  }

  it.each([
    ['jutro 18 odebrać paczkę', 'Odebrać paczkę | 2026-12-18 18:00'],
    ['oddać książkę', 'Oddać książkę | none'],
    ['dziś kupić chleb', 'Kupić chleb | 2026-12-17'],
    ['kupić prezent na jutro', 'Kupić prezent | 2026-12-18'],
    ['pojutrze o 7:30 wynieść śmieci', 'Wynieść śmieci | 2026-12-19 07:30'],
    ['pt dentysta', 'Dentysta | 2026-12-18'],
    ['w piątek fryzjer 16:00', 'Fryzjer | 2026-12-18 16:00'],
    ['w czwartek basen', 'Basen | 2026-12-24'],
    ['oddać raport do środy', 'Oddać raport | 2026-12-23'],
    ['za 3 dni zadzwonić do Pauliny', 'Zadzwonić do Pauliny | 2026-12-20'],
    ['za tydzień przegląd auta', 'Przegląd auta | 2026-12-24'],
    ['za dwa miesiące szczepienie', 'Szczepienie | 2027-02-17'],
    ['24.12 wigilia', 'Wigilia | 2026-12-24'],
    ['wigilia 24 grudnia 17', 'Wigilia | 2026-12-24 17:00'],
    ['3 stycznia zapisy', 'Zapisy | 2027-01-03'],
    ['10.12 zeznanie', 'Zeznanie | 2027-12-10'],
    ['29.02.2028 urodziny', 'Urodziny | 2028-02-29'],
    ['2027-01-05 przegląd', 'Przegląd | 2027-01-05'],
    ['dentysta 18.12 18.30', 'Dentysta | 2026-12-18 18:30'],
    ['jutro o 6 wieczorem kino', 'Kino | 2026-12-18 18:00'],
    ['co drugi piątek 18 wynieść śmieci', 'Wynieść śmieci | 2026-12-18 18:00'],
  ])('understands the day and the hour in "%s"', (text, expected) => {
    expect(summaryOf(text)).toBe(expected);
  });

  it.each([
    ['tomorrow at 6 pm pick up the parcel', 'Pick up the parcel | 2026-12-18 18:00'],
    ['dentist on friday 10:30', 'Dentist | 2026-12-18 10:30'],
    ['in 2 weeks return the book', 'Return the book | 2026-12-31'],
    ['24 december call grandma', 'Call grandma | 2026-12-24'],
  ])('understands English in "%s"', (text, expected) => {
    expect(summaryOf(text)).toBe(expected);
  });

  it('takes the nearest such hour when no day is given', () => {
    expect(summaryOf('o 18 odebrać paczkę')).toBe('Odebrać paczkę | 2026-12-17 18:00');
    expect(summaryOf('o 9 zadzwonić')).toBe('Zadzwonić | 2026-12-18 09:00');
  });

  it.each([
    ['kupić 6 jajek', 'Kupić 6 jajek | none'],
    ['jutro kupić 6 jajek', 'Kupić 6 jajek | 2026-12-18'],
    ['31.02 coś dziwnego', '31.02 coś dziwnego | none'],
    ['   ', ' | none'],
  ])('leaves other numbers in the title of "%s"', (text, expected) => {
    expect(summaryOf(text)).toBe(expected);
  });

  it.each([
    ['internet co miesiąc 10', 'FIXED', 1, 'MONTH', '2027-01-10'],
    ['czynsz co miesiąc', 'FIXED', 1, 'MONTH', '2026-12-17'],
    ['prąd co 2 miesiące 15', 'FIXED', 2, 'MONTH', '2027-01-15'],
    ['pościel co 14 dni', 'AFTER_DONE', 14, 'DAY', '2026-12-17'],
    ['filtr co 2 miesiące', 'AFTER_DONE', 2, 'MONTH', '2026-12-17'],
    ['jutro filtr co 2 miesiące', 'AFTER_DONE', 2, 'MONTH', '2026-12-18'],
    ['śmieci co 2 tygodnie w piątek', 'FIXED', 2, 'WEEK', '2026-12-18'],
    ['podlać kwiaty co tydzień od zrobienia', 'AFTER_DONE', 1, 'WEEK', '2026-12-17'],
    ['śmieci co piątek', 'FIXED', 1, 'WEEK', '2026-12-18'],
    ['śmieci co drugi piątek', 'FIXED', 2, 'WEEK', '2026-12-18'],
    ['urodziny mamy co rok 3 marca', 'FIXED', 1, 'YEAR', '2027-03-03'],
    ['tabletki codziennie', 'AFTER_DONE', 1, 'DAY', '2026-12-17'],
    ['rent every month', 'FIXED', 1, 'MONTH', '2026-12-17'],
  ])('understands how often in "%s"', (text, kind, count, unit, day) => {
    const { recurrence, due } = read(text);

    expect(recurrence).toEqual({ kind, every: { count, unit } });
    expect(due?.date).toBe(day);
  });

  it('starts in a month that has the 31st', () => {
    const february: SentenceMoment = { day: '2027-02-01', time: '10:00' };

    expect(taskSentenceService.read('czynsz co miesiąc 31', february).due?.date).toBe('2027-03-31');
  });

  it('understands when to remind', () => {
    const { title, due, reminder } = read('pt dentysta przypomnij 2 dni wcześniej');

    expect(title).toBe('Dentysta');
    expect(due?.date).toBe('2026-12-18');
    expect(reminder).toEqual({ before: { count: 2, unit: 'DAY' }, every: null });
    expect(read('jutro basen przypomnij dzień wcześniej').reminder?.before.count).toBe(1);
  });

  it('reminds on the day unless the sentence says otherwise', () => {
    expect(read('jutro dentysta').reminder).toEqual(ON_THE_DAY);
    expect(read('oddać książkę').reminder).toBeNull();
  });

  it('keeps the rest of the sentence as it was written', () => {
    expect(read('Jutro zadzwonić do Łukasza, potem do PZU').title).toBe(
      'Zadzwonić do Łukasza, potem do PZU',
    );
    expect(read('dentysta, jutro').title).toBe('Dentysta');
    expect(read('mama – tata').title).toBe('Mama – tata');
  });

  it('cuts a title longer than a task can have', () => {
    expect(read('a'.repeat(250)).title).toHaveLength(200);
  });

  it.each([
    ['przypomnij 3h wcześniej', '3 HOUR'],
    ['przypomnij 3 h wcześniej', '3 HOUR'],
    ['przypomnij godzinę wcześniej', '1 HOUR'],
    ['przypomnij dwie godziny przed', '2 HOUR'],
    ['przypomnij 12 godzin przed terminem', '12 HOUR'],
    ['przypomnij pół godziny przed', '30 MINUTE'],
    ['przypomnij 15 minut wcześniej', '15 MINUTE'],
    ['przypomnij 45 min wcześniej', '45 MINUTE'],
    ['przypominaj 3h wcześniej co godzinę', '3 HOUR every 1 HOUR'],
    ['przypomnij 3h wcześniej, potem co 10 minut', '3 HOUR every 10 MINUTE'],
    ['przypomnij 3h wcześniej i co pół godziny', '3 HOUR every 30 MINUTE'],
    ['przypomnij 2 dni wcześniej codziennie', '2 DAY every 1 DAY'],
    ['przypominaj co 2 godziny', '0 DAY every 2 HOUR'],
    ['przypominaj codziennie', '0 DAY every 1 DAY'],
    ['przypomnij w dniu, potem co godzinę', '0 DAY every 1 HOUR'],
    ['remind me 3 hours before', '3 HOUR'],
    ['remind me an hour before, then every 20 minutes', '1 HOUR every 20 MINUTE'],
    ['remind me half an hour earlier', '30 MINUTE'],
    ['remind me every 2 hours', '0 DAY every 2 HOUR'],
  ])('reminds by the clock after "%s"', (asked, expected) => {
    const { title, due, reminder, recurrence } = read(`jutro 18 odebrać paczkę ${asked}`);
    const { before, every } = reminder!;
    const repeat = every ? ` every ${every.count} ${every.unit}` : '';

    expect(`${before.count} ${before.unit}${repeat}`).toBe(expected);
    expect(title).toBe('Odebrać paczkę');
    expect(due).toEqual({ date: '2026-12-18', time: '18:00' });
    expect(recurrence).toBeNull();
  });

  it('does not take the hours of the title for a reminder', () => {
    expect(summaryOf('wyjść na 2 godziny')).toBe('Wyjść na 2 godziny | none');
    expect(read('jutro brać lek co 8 godzin').reminder).toEqual(ON_THE_DAY);
  });

  it.each([
    ['leki co 12 godzin', 'FIXED', 12, 'Leki | 2026-12-17 10:00'],
    ['leki co 12 godzin o 20', 'FIXED', 12, 'Leki | 2026-12-17 20:00'],
    ['leki co 12 godzin o 8', 'FIXED', 12, 'Leki | 2026-12-18 08:00'],
    ['jutro brać lek co 8 godzin', 'FIXED', 8, 'Brać lek | 2026-12-18 10:00'],
    ['leki co 8 h od zrobienia', 'AFTER_DONE', 8, 'Leki | 2026-12-17 10:00'],
    ['pills every 6 hours', 'FIXED', 6, 'Pills | 2026-12-17 10:00'],
  ])('repeats every few hours in "%s"', (text, kind, count, summary) => {
    expect(read(text).recurrence).toEqual({ kind, every: { count, unit: 'HOUR' } });
    expect(summaryOf(text)).toBe(summary);
  });

  it.each([
    ['krople do oczu co 3 godziny nie w nocy', 'Krople do oczu | 2026-12-17 10:00'],
    ['krople do oczu nie w nocy co 3 godziny', 'Krople do oczu | 2026-12-17 10:00'],
    ['krople co 3 godziny bez nocy', 'Krople | 2026-12-17 10:00'],
    ['eye drops every 3 hours not at night', 'Eye drops | 2026-12-17 10:00'],
  ])('waits out the night in "%s"', (text, summary) => {
    expect(read(text).recurrence).toEqual({
      kind: 'FIXED',
      every: { count: 3, unit: 'HOUR' },
      quietAtNight: true,
    });
    expect(summaryOf(text)).toBe(summary);
  });

  it('keeps the night in the title of a task not repeated by the hour', () => {
    expect(summaryOf('jutro spać nie w nocy')).toBe('Spać nie w nocy | 2026-12-18');
    expect(read('podlać kwiaty co tydzień nie w nocy').recurrence?.quietAtNight).toBeUndefined();
  });

  it('keeps reminding every few hours apart from repeating', () => {
    const { recurrence, reminder } = read('jutro 18 dentysta przypominaj co 2 godziny');

    expect(recurrence).toBeNull();
    expect(reminder?.every).toEqual({ count: 2, unit: 'HOUR' });
  });

  it('keeps the recurrence next to a reminder by the clock', () => {
    const { recurrence, reminder } = read('co piątek 18 śmieci przypomnij godzinę wcześniej');

    expect(recurrence).toEqual({ kind: 'FIXED', every: { count: 1, unit: 'WEEK' } });
    expect(reminder?.before).toEqual({ count: 1, unit: 'HOUR' });
    expect(read('jutro basen przypomnij dzień wcześniej co tydzień').recurrence?.every.unit).toBe(
      'WEEK',
    );
  });
});
