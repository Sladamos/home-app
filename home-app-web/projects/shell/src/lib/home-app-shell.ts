import { provideHttpClient, withFetch } from '@angular/common/http';
import {
  EnvironmentProviders,
  Provider,
  inject,
  isDevMode,
  provideAppInitializer,
  provideBrowserGlobalErrorListeners,
} from '@angular/core';
import { provideTransloco } from '@jsverse/transloco';
import { APP_LANGUAGES, DEFAULT_LANGUAGE } from './core/i18n/app-language';
import { LanguageService } from './core/i18n/language.service';
import { TranslationHttpLoader } from './core/i18n/translation-http-loader';
import { ThemeService } from './core/theme/theme.service';
import { CURRENT_MODULE, HOME_APP_MODULES, HomeAppModule } from './modules/home-app-module';

export function provideHomeAppShell(
  currentModule: HomeAppModule,
  installedModules: readonly HomeAppModule[],
): (Provider | EnvironmentProviders)[] {
  return [
    provideBrowserGlobalErrorListeners(),
    provideHttpClient(withFetch()),
    { provide: CURRENT_MODULE, useValue: currentModule },
    { provide: HOME_APP_MODULES, useValue: installedModules },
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
      return inject(LanguageService).start();
    }),
  ];
}
