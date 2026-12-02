import { Injectable, inject, signal } from '@angular/core';
import { BookApiService } from '../data/book-api.service';
import { GenreView } from '../data/book-models';

@Injectable({ providedIn: 'root' })
export class BookGenreService {
  private readonly bookApiService = inject(BookApiService);

  readonly genres = signal<GenreView[]>([]);

  load(): void {
    this.bookApiService.genres().subscribe({
      next: (genres) => this.genres.set(genres),
      error: () => this.genres.set([]),
    });
  }
}
