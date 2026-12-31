import { NgComponentOutlet } from '@angular/common';
import { ChangeDetectionStrategy, Component, OnInit, inject } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { AppIcon } from '../app-icon';
import { APP_LANGUAGES, AppLanguage } from '../core/i18n/app-language';
import { LocalFormatService } from '../core/i18n/local-format.service';
import { LanguageService } from '../core/i18n/language.service';
import { AppTheme } from '../core/theme/app-theme';
import { ThemeService } from '../core/theme/theme.service';
import { GuestsPage } from '../guests/guests-page';
import { PhonesPage } from '../phones/phones-page';
import { DesktopShortcutService } from './desktop-shortcut.service';
import { ModuleChoiceService, OfferedModule } from './module-choice.service';
import { MODULE_SETTINGS } from './module-settings';
import { SettingsBox } from './settings-box';
import { WholeBackupService } from './whole-backup.service';

const OWN_LANGUAGE_NAMES: Record<AppLanguage, string> = { pl: 'Polski', en: 'English' };
const BYTES_IN_MEGABYTE = 1024 * 1024;
const THEMES: readonly AppTheme[] = ['light', 'dark'];

@Component({
  selector: 'app-settings-page',
  imports: [AppIcon, GuestsPage, NgComponentOutlet, PhonesPage, SettingsBox, TranslocoDirective],
  templateUrl: './settings-page.html',
  styleUrl: './settings-page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SettingsPage implements OnInit {
  protected readonly languageService = inject(LanguageService);
  protected readonly themeService = inject(ThemeService);
  protected readonly desktopShortcutService = inject(DesktopShortcutService);
  protected readonly moduleChoiceService = inject(ModuleChoiceService);
  protected readonly wholeBackupService = inject(WholeBackupService);
  private readonly localFormatService = inject(LocalFormatService);
  protected readonly moduleSettingsShown = inject(MODULE_SETTINGS);
  protected readonly languages = APP_LANGUAGES;
  protected readonly ownLanguageNames = OWN_LANGUAGE_NAMES;
  protected readonly themes = THEMES;

  ngOnInit(): void {
    this.desktopShortcutService.load();
    this.moduleChoiceService.load();
  }

  protected changeShortcut(event: Event): void {
    const shortcutSwitch = event.target as HTMLInputElement;
    this.desktopShortcutService.change(shortcutSwitch.checked);
  }

  protected changeModule(module: OfferedModule, event: Event): void {
    const moduleSwitch = event.target as HTMLInputElement;
    const chosen = moduleSwitch.checked;
    moduleSwitch.checked = module.chosen;
    this.moduleChoiceService.change(module, chosen);
  }

  protected canBeChanged(module: OfferedModule): boolean {
    const free = this.moduleChoiceService.changedModule() === null;
    return free && module.available && !this.moduleChoiceService.isOnlyOne(module);
  }

  protected detailKeyOf(module: OfferedModule): string {
    if (!module.available) {
      return 'settings.modules.needsCore';
    }
    if (!module.installed) {
      const downloading = this.moduleChoiceService.changedModule() === module.id;
      return downloading ? 'settings.modules.downloading' : 'settings.modules.toDownload';
    }
    return module.chosen ? 'settings.modules.version' : 'settings.modules.off';
  }

  protected detailOf(module: OfferedModule): Record<string, string> {
    const megabytes = this.localFormatService.number(module.downloadBytes / BYTES_IN_MEGABYTE, 1);
    return { version: module.version, core: module.requiredCore, megabytes };
  }
}
