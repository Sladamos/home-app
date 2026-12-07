import { HttpClient } from '@angular/common/http';
import { ErrorHandler, Injectable, Injector, inject } from '@angular/core';

const CLIENT_ERRORS = '/api/core/client-errors';

interface ClientErrorReport {
  readonly message: string;
  readonly stack: string | null;
  readonly page: string;
}

@Injectable()
export class ReportingErrorHandler implements ErrorHandler {
  private readonly injector = inject(Injector);
  private sending = false;

  handleError(error: unknown): void {
    console.error(error);
    if (this.sending) {
      return;
    }
    this.sending = true;
    const http = this.injector.get(HttpClient);
    http.post<void>(CLIENT_ERRORS, this.reportOf(error)).subscribe({
      next: () => (this.sending = false),
      error: () => (this.sending = false),
    });
  }

  private reportOf(error: unknown): ClientErrorReport {
    const page = window.location.pathname;
    if (error instanceof Error) {
      return { message: `${error.name}: ${error.message}`, stack: error.stack ?? null, page };
    }
    return { message: String(error), stack: null, page };
  }
}
