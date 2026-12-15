import { ChangeDetectionStrategy, Component, OnInit, inject } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { APP_LANGUAGES, AppLanguage } from '../core/i18n/app-language';
import { LanguageService } from '../core/i18n/language.service';
import { AppTheme } from '../core/theme/app-theme';
import { ThemeService } from '../core/theme/theme.service';
import { PhonesPage } from '../phones/phones-page';
import { DesktopShortcutService } from './desktop-shortcut.service';

const OWN_LANGUAGE_NAMES: Record<AppLanguage, string> = { pl: 'Polski', en: 'English' };
const THEMES: readonly AppTheme[] = ['light', 'dark'];

@Component({
  selector: 'app-settings-page',
  imports: [PhonesPage, TranslocoDirective],
  templateUrl: './settings-page.html',
  styleUrl: './settings-page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SettingsPage implements OnInit {
  protected readonly languageService = inject(LanguageService);
  protected readonly themeService = inject(ThemeService);
  protected readonly desktopShortcutService = inject(DesktopShortcutService);
  protected readonly languages = APP_LANGUAGES;
  protected readonly ownLanguageNames = OWN_LANGUAGE_NAMES;
  protected readonly themes = THEMES;

  ngOnInit(): void {
    this.desktopShortcutService.load();
  }

  protected changeShortcut(event: Event): void {
    const shortcutSwitch = event.target as HTMLInputElement;
    this.desktopShortcutService.change(shortcutSwitch.checked);
  }
}
