import { TranslocoTestingModule } from '@jsverse/transloco';
import en from '../../public/i18n/en.json';
import pl from '../../public/i18n/pl.json';

export const translationTesting = TranslocoTestingModule.forRoot({
  langs: { pl, en },
  translocoConfig: { availableLangs: ['pl', 'en'], defaultLang: 'pl', reRenderOnLangChange: true },
  preloadLangs: true,
});
