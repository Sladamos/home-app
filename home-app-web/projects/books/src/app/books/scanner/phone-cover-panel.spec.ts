import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideTransloco } from '@jsverse/transloco';
import { PhoneCoverPanel } from './phone-cover-panel';
import { SCAN_REFRESH_MILLIS } from './phone-scanner.service';

const SESSION_ID = '0b6c1d2e-3f40-4a5b-8c6d-7e8f90a1b2c3';
const SESSION = `/api/books/scanner/sessions/${SESSION_ID}`;

describe('PhoneCoverPanel', () => {
  let http: HttpTestingController;

  beforeEach(() => {
    vi.useFakeTimers();
    vi.spyOn(crypto, 'randomUUID').mockReturnValue(SESSION_ID);
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideTransloco({ config: { availableLangs: ['pl'], defaultLang: 'pl' } }),
      ],
    });
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    vi.useRealTimers();
    vi.restoreAllMocks();
  });

  it('asks the phone for the cover of the book, hands over the photo and ends the session', () => {
    const photo = new Blob(['jpeg'], { type: 'image/jpeg' });
    const fixture = TestBed.createComponent(PhoneCoverPanel);
    fixture.componentRef.setInput('title', ' Potop ');
    const picked: Blob[] = [];
    fixture.componentInstance.picked.subscribe((file) => picked.push(file));
    fixture.detectChanges();

    http
      .expectOne('/api/core/phones')
      .flush({ available: true, phones: [{ id: 'phone-1', name: 'Pixel 8' }] });
    const start = http.expectOne(SESSION);
    expect(start.request.method).toBe('PUT');
    expect(start.request.body).toEqual({ coverFor: 'Potop' });
    start.flush(null);

    vi.advanceTimersByTime(0);
    http.expectOne(SESSION).flush({ expired: false, books: [], covers: { forBook: false } });
    vi.advanceTimersByTime(SCAN_REFRESH_MILLIS);
    http.expectOne(SESSION).flush({ expired: false, books: [], covers: { forBook: true } });
    http.expectOne(`${SESSION}/book-cover`).flush(photo);

    expect(picked).toEqual([photo]);

    fixture.destroy();
    expect(http.expectOne(SESSION).request.method).toBe('DELETE');
  });

  it('asks the phone for a cover also when the book has no title yet', () => {
    const fixture = TestBed.createComponent(PhoneCoverPanel);
    fixture.componentRef.setInput('title', ' ');
    fixture.detectChanges();

    expect(http.expectOne(SESSION).request.body).toEqual({ coverFor: 'books.form.newTitle' });
  });
});
