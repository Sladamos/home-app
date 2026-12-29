import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ShelfFilterOptionsService } from './shelf-filter-options.service';

describe('ShelfFilterOptionsService', () => {
  let shelfFilterOptionsService: ShelfFilterOptionsService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    shelfFilterOptionsService = TestBed.inject(ShelfFilterOptionsService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('offers only the colours, bindings and languages of the library', () => {
    shelfFilterOptionsService.load();
    http
      .expectOne('/api/books/filter-options')
      .flush({ colors: ['RED', 'BLUE'], bindings: ['PAPERBACK'], languages: ['pl', 'en'] });

    expect(shelfFilterOptionsService.colors()).toEqual(['RED', 'BLUE']);
    expect(shelfFilterOptionsService.bindings()).toEqual(['PAPERBACK']);
    expect(shelfFilterOptionsService.languages()).toEqual(['pl', 'en']);
  });

  it('keeps a chosen value offered when no book has it any more', () => {
    expect(shelfFilterOptionsService.withChosen(['RED'], 'GRAY')).toEqual(['RED', 'GRAY']);
    expect(shelfFilterOptionsService.withChosen(['RED'], 'RED')).toEqual(['RED']);
    expect(shelfFilterOptionsService.withChosen(['RED'], null)).toEqual(['RED']);
  });

  it('offers no choice between fewer than two values, unless one is chosen', () => {
    expect(shelfFilterOptionsService.choiceOf(['ON_SHELF'], null)).toEqual([]);
    expect(shelfFilterOptionsService.choiceOf([], null)).toEqual([]);
    expect(shelfFilterOptionsService.choiceOf(['ON_SHELF', 'WISHLIST'], null)).toEqual([
      'ON_SHELF',
      'WISHLIST',
    ]);
    expect(shelfFilterOptionsService.choiceOf(['ON_SHELF'], 'ON_SHELF')).toEqual(['ON_SHELF']);
    expect(shelfFilterOptionsService.choiceOf([], 'WISHLIST')).toEqual(['WISHLIST']);
  });

  it('offers the reading shelves without the one that repeats the unread books', () => {
    expect(shelfFilterOptionsService.readingShelves).toEqual([
      'READING',
      'FINISHED',
      'NOT_FINISHED',
      'FAVORITE',
    ]);
  });

  it('offers nothing when the options cannot be loaded', () => {
    shelfFilterOptionsService.load();
    http
      .expectOne('/api/books/filter-options')
      .flush('down', { status: 503, statusText: 'Service Unavailable' });

    expect(shelfFilterOptionsService.colors()).toEqual([]);
    expect(shelfFilterOptionsService.languages()).toEqual([]);
  });
});
