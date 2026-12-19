import { InjectionToken, Type } from '@angular/core';

export const MODULE_SETTINGS = new InjectionToken<readonly Type<unknown>[]>('MODULE_SETTINGS', {
  providedIn: 'root',
  factory: () => [],
});
