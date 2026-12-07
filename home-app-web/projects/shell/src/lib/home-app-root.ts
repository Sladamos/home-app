import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { ConfirmHost } from './core/confirm/confirm-host';
import { LanguageService } from './core/i18n/language.service';
import { ToastHost } from './core/toast/toast-host';
import { AppHeader } from './header/app-header';

@Component({
  selector: 'app-root',
  imports: [AppHeader, ConfirmHost, RouterOutlet, ToastHost, TranslocoDirective],
  template: `
    <app-header />
    <main class="app-main">
      <router-outlet />
    </main>
    <app-toast-host />
    <app-confirm-host />
    @if (languageService.switching()) {
      <div
        class="language-loading"
        role="status"
        data-testid="language-loading"
        *transloco="let t"
        [attr.aria-label]="t('language.loading')"
      >
        <span class="spinner" aria-hidden="true"></span>
      </div>
    }
  `,
  styleUrl: './home-app-root.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class HomeAppRoot {
  protected readonly languageService = inject(LanguageService);
}
