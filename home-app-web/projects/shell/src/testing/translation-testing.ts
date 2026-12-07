import { ModuleWithProviders } from '@angular/core';
import { Translation, TranslocoTestingModule } from '@jsverse/transloco';
import { mergedTranslation } from '../lib/core/i18n/merged-translation';
import en from '../../i18n/en.json';
import pl from '../../i18n/pl.json';

export function translationTestingWith(
  modulePl: Translation,
  moduleEn: Translation,
): ModuleWithProviders<TranslocoTestingModule> {
  return TranslocoTestingModule.forRoot({
    langs: { pl: mergedTranslation(pl, modulePl), en: mergedTranslation(en, moduleEn) },
    translocoConfig: {
      availableLangs: ['pl', 'en'],
      defaultLang: 'pl',
      reRenderOnLangChange: true,
    },
    preloadLangs: true,
  });
}

export const translationTesting = translationTestingWith({}, {});
