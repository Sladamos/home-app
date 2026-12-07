import { DestroyRef, Injectable, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Observable, catchError, from, mergeMap, of, switchMap } from 'rxjs';
import { BookApiService } from '../data/book-api.service';
import { CoverFingerprint, CoverPicture, looksTheSame, pictureOf } from './cover-fingerprint';

export type CoverState = 'loading' | 'ready' | 'hidden';

export interface CoverTile {
  key: string;
  otherEdition: boolean;
  state: CoverState;
  file: Blob | null;
  url: string | null;
}

export interface CoverOffer {
  key?: string;
  otherEdition?: boolean;
}

interface LoadedCover {
  key: string;
  file: Blob | null;
  picture: CoverPicture | null;
}

const COVERS_AT_ONCE = 2;
export const PASTED_COVER = 'pasted';

@Injectable()
export class IsbnCoverTiles {
  private readonly bookApiService = inject(BookApiService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly coverFingerprints = new Map<string, CoverFingerprint>();
  private isbn = '';

  readonly covers = signal<CoverTile[]>([]);
  readonly chosen = signal<string | null>(null);
  readonly shown = computed(() => this.covers().filter((cover) => cover.state === 'ready'));
  readonly loading = computed(() => this.covers().some((cover) => cover.state === 'loading'));
  readonly chosenTile = computed(() => {
    const chosen = this.chosen();
    return this.shown().find((cover) => cover.key === chosen) ?? null;
  });

  constructor() {
    this.destroyRef.onDestroy(() => this.forgetPictures(this.covers()));
  }

  show(isbn: string, offers: readonly CoverOffer[]): void {
    this.isbn = isbn;
    this.forgetPictures(this.covers());
    this.coverFingerprints.clear();
    const covers: CoverTile[] = offers.map((offer) => ({
      key: offer.key ?? '',
      otherEdition: offer.otherEdition ?? false,
      state: 'loading',
      file: null,
      url: null,
    }));
    this.covers.set(covers);
    this.chosen.set(covers[0]?.key ?? null);
    from(covers.map((cover) => cover.key))
      .pipe(
        mergeMap((key) => this.loadedCover(key), COVERS_AT_ONCE),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((loaded) => this.showCover(loaded));
  }

  usePasted(picture: Blob): void {
    const pasted: CoverTile = {
      key: PASTED_COVER,
      otherEdition: false,
      state: 'ready',
      file: picture,
      url: URL.createObjectURL(picture),
    };
    this.covers.update((covers) => {
      this.forgetPictures(covers.filter((cover) => cover.key === PASTED_COVER));
      return [pasted, ...covers.filter((cover) => cover.key !== PASTED_COVER)];
    });
    this.chosen.set(PASTED_COVER);
  }

  fileOf(tile: CoverTile): Observable<Blob> {
    return tile.file ? of(tile.file) : this.bookApiService.lookupCover(this.isbn, tile.key);
  }

  hide(key: string): void {
    this.covers.update((covers) =>
      covers.map((cover) => (cover.key === key ? { ...cover, state: 'hidden' } : cover)),
    );
    if (this.chosen() === key) {
      this.chosen.set(this.shown()[0]?.key ?? null);
    }
  }

  private loadedCover(key: string): Observable<LoadedCover> {
    return this.bookApiService.lookupCover(this.isbn, key).pipe(
      switchMap(async (file) => ({ key, file, picture: await pictureOf(file) })),
      catchError(() => of({ key, file: null, picture: null })),
    );
  }

  private sameCoverAs(fingerprint: CoverFingerprint | null): CoverTile | undefined {
    if (!fingerprint) {
      return undefined;
    }
    return this.covers().find((cover) => {
      const shown = this.coverFingerprints.get(cover.key);
      return cover.state === 'ready' && shown !== undefined && looksTheSame(shown, fingerprint);
    });
  }

  private showCover(loaded: LoadedCover): void {
    const { key, file, picture } = loaded;
    if (!file) {
      this.hide(key);
      return;
    }
    const tile = this.covers().find((cover) => cover.key === key);
    if (tile?.otherEdition && picture?.coverShaped === false) {
      this.hide(key);
      return;
    }
    const fingerprint = picture?.fingerprint ?? null;
    const same = this.sameCoverAs(fingerprint);
    if (same && (tile?.otherEdition || !same.otherEdition)) {
      this.hide(key);
      return;
    }
    if (same) {
      this.hide(same.key);
    }
    if (fingerprint) {
      this.coverFingerprints.set(key, fingerprint);
    }
    const url = URL.createObjectURL(file);
    this.covers.update((covers) =>
      covers.map((cover) => (cover.key === key ? { ...cover, state: 'ready', file, url } : cover)),
    );
    if (this.chosen() === null) {
      this.chosen.set(key);
    }
  }

  private forgetPictures(covers: readonly CoverTile[]): void {
    covers.forEach((cover) => cover.url && URL.revokeObjectURL(cover.url));
  }
}
