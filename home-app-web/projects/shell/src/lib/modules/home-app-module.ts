import { InjectionToken } from '@angular/core';
import { IconName } from '../app-icon';
import { AppLanguage } from '../core/i18n/app-language';

export interface HomeAppModule {
  readonly id: string;
  readonly path: string;
  readonly icon: IconName;
  readonly names: Readonly<Record<AppLanguage, string>>;
}

export const HOME_APP_MODULES = new InjectionToken<readonly HomeAppModule[]>('HOME_APP_MODULES');

export const CURRENT_MODULE = new InjectionToken<HomeAppModule>('CURRENT_MODULE');
