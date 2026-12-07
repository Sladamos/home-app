import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { ToastService } from './toast.service';

@Component({
  selector: 'app-toast-host',
  imports: [TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      @if (toastService.current(); as toast) {
        <div class="toast" role="status" data-testid="toast">
          <span>{{ t(toast.messageKey, toast.params) }}</span>
          @if (toast.undo) {
            <button type="button" (click)="toastService.undo()">{{ t('app.undo') }}</button>
          }
        </div>
      }
    </ng-container>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ToastHost {
  protected readonly toastService = inject(ToastService);
}
