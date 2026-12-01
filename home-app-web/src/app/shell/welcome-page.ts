import { ChangeDetectionStrategy, Component } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';

@Component({
  selector: 'app-welcome-page',
  imports: [TranslocoDirective],
  template: `
    <section class="welcome" *transloco="let t">
      <h1>{{ t('welcome.heading') }}</h1>
      <p>{{ t('welcome.text') }}</p>
    </section>
  `,
  styles: `
    .welcome {
      max-width: 720px;
      margin: 64px auto;
      padding: 40px;
      border-radius: var(--r-dialog);
      background: var(--hero-bg);
      color: #fff;
      box-shadow: var(--shadow);
    }

    h1 {
      margin: 0 0 12px;
      font-family: var(--display);
      font-weight: 800;
      font-size: clamp(1.6rem, 3vw, 2.2rem);
      letter-spacing: -0.02em;
    }

    p {
      margin: 0;
      line-height: 1.6;
      opacity: 0.92;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class WelcomePage {}
