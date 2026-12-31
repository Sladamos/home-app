import { InjectionToken } from '@angular/core';
import { IconName } from '../app-icon';
import { AppLanguage } from '../core/i18n/app-language';

export type ModuleAccent = 'violet' | 'teal' | 'amber' | 'green' | 'coral';

export interface HomeAppModule {
  readonly id: string;
  readonly path: string;
  readonly icon: IconName;
  readonly accent: ModuleAccent;
  readonly names: Readonly<Record<AppLanguage, string>>;
}

export const CURRENT_MODULE = new InjectionToken<HomeAppModule>('CURRENT_MODULE');
