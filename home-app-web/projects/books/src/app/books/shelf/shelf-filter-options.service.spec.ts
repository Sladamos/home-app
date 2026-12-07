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

  it('offers nothing when the options cannot be loaded', () => {
    shelfFilterOptionsService.load();
    http
      .expectOne('/api/books/filter-options')
      .flush('down', { status: 503, statusText: 'Service Unavailable' });

    expect(shelfFilterOptionsService.colors()).toEqual([]);
    expect(shelfFilterOptionsService.languages()).toEqual([]);
  });
});
