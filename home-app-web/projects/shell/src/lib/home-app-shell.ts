import { provideHttpClient, withFetch } from '@angular/common/http';
import {
  EnvironmentProviders,
  ErrorHandler,
  Provider,
  inject,
  isDevMode,
  provideAppInitializer,
  provideBrowserGlobalErrorListeners,
} from '@angular/core';
import { provideTransloco } from '@jsverse/transloco';
import { ReportingErrorHandler } from './core/errors/reporting-error-handler';
import { APP_LANGUAGES, DEFAULT_LANGUAGE } from './core/i18n/app-language';
import { LanguageService } from './core/i18n/language.service';
import { TranslationHttpLoader } from './core/i18n/translation-http-loader';
import { ThemeService } from './core/theme/theme.service';
import { CURRENT_MODULE, HomeAppModule } from './modules/home-app-module';
import { InstalledModulesService } from './modules/installed-modules.service';
import { PhonesService } from './phones/phones.service';

export function provideHomeAppShell(
  currentModule: HomeAppModule,
): (Provider | EnvironmentProviders)[] {
  return [
    provideBrowserGlobalErrorListeners(),
    { provide: ErrorHandler, useClass: ReportingErrorHandler },
    provideHttpClient(withFetch()),
    { provide: CURRENT_MODULE, useValue: currentModule },
    provideTransloco({
      config: {
        availableLangs: [...APP_LANGUAGES],
        defaultLang: DEFAULT_LANGUAGE,
        fallbackLang: DEFAULT_LANGUAGE,
        reRenderOnLangChange: true,
        prodMode: !isDevMode(),
        missingHandler: { logMissingKey: true, useFallbackTranslation: true },
      },
      loader: TranslationHttpLoader,
    }),
    provideAppInitializer(() => {
      inject(ThemeService).start();
      inject(InstalledModulesService).load();
      inject(PhonesService).load();
      return inject(LanguageService).start();
    }),
  ];
}
