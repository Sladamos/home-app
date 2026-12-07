import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { BookPublisherService } from './book-publisher.service';

describe('BookPublisherService', () => {
  let bookPublisherService: BookPublisherService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    bookPublisherService = TestBed.inject(BookPublisherService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('offers the publishers already in the library', () => {
    bookPublisherService.load();
    http.expectOne('/api/books/publishers').flush(['Albatros', 'Znak']);

    expect(bookPublisherService.publishers()).toEqual(['Albatros', 'Znak']);
  });

  it('offers nothing when the publishers cannot be read', () => {
    bookPublisherService.load();
    http
      .expectOne('/api/books/publishers')
      .flush('down', { status: 503, statusText: 'Service Unavailable' });

    expect(bookPublisherService.publishers()).toEqual([]);
  });
});
