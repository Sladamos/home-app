import { CdkMenu, CdkMenuItem, CdkMenuTrigger } from '@angular/cdk/menu';
import { ChangeDetectionStrategy, Component, inject, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { AppIcon } from '../app-icon';
import { LanguageService } from '../core/i18n/language.service';
import { HomeAppModule } from '../modules/home-app-module';

@Component({
  selector: 'app-module-menu',
  imports: [AppIcon, CdkMenu, CdkMenuItem, CdkMenuTrigger, TranslocoDirective],
  templateUrl: './module-menu.html',
  styleUrl: './module-menu.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ModuleMenu {
  private readonly languageService = inject(LanguageService);

  readonly modules = input.required<readonly HomeAppModule[]>();
  readonly currentModule = input.required<HomeAppModule>();

  protected nameOf(module: HomeAppModule): string {
    return module.names[this.languageService.current()];
  }
}
