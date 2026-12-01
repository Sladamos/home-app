import { NgTemplateOutlet } from '@angular/common';
import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { HeaderToolsService } from '../core/header-tools.service';
import { APP_LANGUAGES } from '../core/i18n/app-language';
import { LanguageService } from '../core/i18n/language.service';
import { ThemeService } from '../core/theme/theme.service';

@Component({
  selector: 'app-header',
  imports: [NgTemplateOutlet, RouterLink, TranslocoDirective],
  templateUrl: './app-header.html',
  styleUrl: './app-header.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AppHeader {
  protected readonly languageService = inject(LanguageService);
  protected readonly themeService = inject(ThemeService);
  protected readonly headerToolsService = inject(HeaderToolsService);
  protected readonly languages = APP_LANGUAGES;
}
