import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Translation, TranslocoLoader } from '@jsverse/transloco';
import { Observable, forkJoin } from 'rxjs';
import { map } from 'rxjs/operators';
import { mergedTranslation } from './merged-translation';

@Injectable({ providedIn: 'root' })
export class TranslationHttpLoader implements TranslocoLoader {
  private readonly http = inject(HttpClient);

  getTranslation(language: string): Observable<Translation> {
    const shared = this.http.get<Translation>(`i18n/shell/${language}.json`);
    const own = this.http.get<Translation>(`i18n/${language}.json`);
    return forkJoin([shared, own]).pipe(
      map(([sharedTexts, ownTexts]) => mergedTranslation(sharedTexts, ownTexts)),
    );
  }
}
