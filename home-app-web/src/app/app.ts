import { ChangeDetectionStrategy, Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { ConfirmHost } from './core/confirm/confirm-host';
import { ToastHost } from './core/toast/toast-host';
import { AppHeader } from './shell/app-header';

@Component({
  selector: 'app-root',
  imports: [AppHeader, ConfirmHost, RouterOutlet, ToastHost],
  template: `
    <app-header />
    <main class="app-main">
      <router-outlet />
    </main>
    <app-toast-host />
    <app-confirm-host />
  `,
  styleUrl: './app.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class App {}
