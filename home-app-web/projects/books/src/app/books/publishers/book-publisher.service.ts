import { Injectable, inject, signal } from '@angular/core';
import { BookApiService } from '../data/book-api.service';

@Injectable({ providedIn: 'root' })
export class BookPublisherService {
  private readonly bookApiService = inject(BookApiService);

  readonly publishers = signal<string[]>([]);

  load(): void {
    this.bookApiService.publishers().subscribe({
      next: (publishers) => this.publishers.set(publishers),
      error: () => this.publishers.set([]),
    });
  }
}
