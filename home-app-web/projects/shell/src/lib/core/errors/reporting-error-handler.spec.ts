import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ReportingErrorHandler } from './reporting-error-handler';

describe('ReportingErrorHandler', () => {
  let reportingErrorHandler: ReportingErrorHandler;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), ReportingErrorHandler],
    });
    reportingErrorHandler = TestBed.inject(ReportingErrorHandler);
    http = TestBed.inject(HttpTestingController);
    vi.spyOn(console, 'error').mockImplementation(() => undefined);
  });

  afterEach(() => http.verify());

  it('sends an error of the page to the HomeApp log', () => {
    reportingErrorHandler.handleError(new TypeError('cover is null'));

    const request = http.expectOne('/api/core/client-errors');
    expect(request.request.method).toBe('POST');
    expect(request.request.body.message).toBe('TypeError: cover is null');
    expect(request.request.body.stack).toContain('cover is null');
    expect(request.request.body.page).toBe(window.location.pathname);
    request.flush(null, { status: 204, statusText: 'No Content' });
  });

  it('sends a thrown value that is not an error', () => {
    reportingErrorHandler.handleError('plain text');

    const request = http.expectOne('/api/core/client-errors');
    expect(request.request.body.message).toBe('plain text');
    request.flush(null, { status: 204, statusText: 'No Content' });
  });

  it('does not send the same error again while it is sent', () => {
    reportingErrorHandler.handleError(new Error('first'));
    reportingErrorHandler.handleError(new Error('second'));

    const requests = http.match('/api/core/client-errors');
    expect(requests.length).toBe(1);
    requests[0].flush('down', { status: 503, statusText: 'Service Unavailable' });

    reportingErrorHandler.handleError(new Error('third'));
    http
      .expectOne('/api/core/client-errors')
      .flush(null, { status: 204, statusText: 'No Content' });
  });
});
