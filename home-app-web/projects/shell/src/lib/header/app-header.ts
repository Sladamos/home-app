import { NgTemplateOutlet } from '@angular/common';
import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { AppIcon } from '../app-icon';
import { HeaderToolsService } from '../core/header-tools.service';
import { APP_LANGUAGES } from '../core/i18n/app-language';
import { LanguageService } from '../core/i18n/language.service';
import { ThemeService } from '../core/theme/theme.service';
import { ModuleMenu } from './module-menu';
import { CURRENT_MODULE, HomeAppModule } from '../modules/home-app-module';
import { InstalledModulesService } from '../modules/installed-modules.service';
import { PhonesService } from '../phones/phones.service';

@Component({
  selector: 'app-header',
  imports: [AppIcon, ModuleMenu, NgTemplateOutlet, RouterLink, TranslocoDirective],
  templateUrl: './app-header.html',
  styleUrl: './app-header.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AppHeader {
  protected readonly languageService = inject(LanguageService);
  protected readonly themeService = inject(ThemeService);
  protected readonly headerToolsService = inject(HeaderToolsService);
  protected readonly phonesService = inject(PhonesService);
  protected readonly languages = APP_LANGUAGES;
  protected readonly modules = inject(InstalledModulesService).modules;
  protected readonly currentModule = inject(CURRENT_MODULE);

  protected nameOf(module: HomeAppModule): string {
    return module.names[this.languageService.current()];
  }
}
