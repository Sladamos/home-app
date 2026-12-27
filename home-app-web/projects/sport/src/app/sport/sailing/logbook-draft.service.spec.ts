import { TestBed } from '@angular/core/testing';
import { LogbookDraft, LogbookDraftService } from './logbook-draft.service';

describe('LogbookDraftService', () => {
  let logbookDraftService: LogbookDraftService;
  let draft: LogbookDraft;

  beforeEach(() => {
    logbookDraftService = TestBed.inject(LogbookDraftService);
    draft = { ...logbookDraftService.empty('2026-07-04'), text: ' Wyjście z Gdyni ', course: '95' };
  });

  it('starts at noon of the given day with a gentle westerly', () => {
    expect(logbookDraftService.empty('2026-07-04')).toEqual({
      day: '2026-07-04',
      time: '12:00',
      windForce: 3,
      windDirection: 'W',
      course: '',
      text: '',
    });
  });

  it('turns a draft into a plan and back', () => {
    const plan = logbookDraftService.planOf({ ...draft, time: '8:05' });

    expect(plan).toEqual({
      at: '2026-07-04T08:05:00',
      windForce: 3,
      windDirection: 'W',
      course: 95,
      text: 'Wyjście z Gdyni',
    });
    expect(logbookDraftService.planOf({ ...draft, course: '' }).course).toBeNull();
    expect(logbookDraftService.draftOf({ id: 'e', ...plan })).toEqual({
      ...draft,
      time: '08:05',
      text: 'Wyjście z Gdyni',
    });
  });

  it('needs a day, a time, a course within a circle and a text', () => {
    expect(logbookDraftService.errorsOf(draft)).toEqual({});
    expect(logbookDraftService.errorsOf({ ...draft, day: '' }).day).toBe(
      'sport.validation.logbookTime',
    );
    expect(logbookDraftService.errorsOf({ ...draft, time: '24:00' }).time).toBe(
      'sport.validation.logbookTime',
    );
    expect(logbookDraftService.errorsOf({ ...draft, course: '360' }).course).toBe(
      'sport.validation.course',
    );
    expect(logbookDraftService.errorsOf({ ...draft, course: '-5' }).course).toBe(
      'sport.validation.course',
    );
    expect(logbookDraftService.errorsOf({ ...draft, course: '0' }).course).toBeUndefined();
    expect(logbookDraftService.errorsOf({ ...draft, text: '  ' }).text).toBe(
      'sport.validation.logbookText',
    );
  });
});
