import {
  ChangeDetectionStrategy,
  Component,
  DOCUMENT,
  inject,
  input,
  output,
  signal,
} from '@angular/core';
import { AppIcon } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';

const COPIED_MILLIS = 1500;

export const PLAIN_TEXT = 'plaintext';
export const CODE_LANGUAGES = [
  { id: 'java', name: 'Java' },
  { id: 'kotlin', name: 'Kotlin' },
  { id: 'typescript', name: 'TypeScript' },
  { id: 'javascript', name: 'JavaScript' },
  { id: 'python', name: 'Python' },
  { id: 'sql', name: 'SQL' },
  { id: 'bash', name: 'Bash' },
  { id: 'json', name: 'JSON' },
  { id: 'yaml', name: 'YAML' },
  { id: 'xml', name: 'HTML / XML' },
  { id: 'css', name: 'CSS' },
  { id: 'cpp', name: 'C++' },
  { id: 'csharp', name: 'C#' },
] as const;

@Component({
  selector: 'app-code-head',
  imports: [AppIcon, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <select
        #chosen
        data-testid="code-language"
        [attr.aria-label]="t('organizer.page.code.language')"
        (change)="languageChosen.emit(chosen.value)"
      >
        <option [value]="plainText" [selected]="!isKnown(language())">
          {{ t('organizer.page.code.plain') }}
        </option>
        @for (known of languages; track known.id) {
          <option [value]="known.id" [selected]="known.id === language()">{{ known.name }}</option>
        }
      </select>
      <button type="button" data-testid="copy-code" (click)="copy()">
        <app-icon name="copy" />
        {{ t(copied() ? 'organizer.page.code.copied' : 'organizer.page.code.copy') }}
      </button>
    </ng-container>
  `,
  host: { class: 'code-bar', contenteditable: 'false' },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CodeHead {
  private readonly document = inject(DOCUMENT);

  readonly language = input(PLAIN_TEXT);
  readonly content = input.required<() => string>();
  readonly languageChosen = output<string>();

  protected readonly languages = CODE_LANGUAGES;
  protected readonly plainText = PLAIN_TEXT;
  protected readonly copied = signal(false);

  protected isKnown(language: string): boolean {
    return CODE_LANGUAGES.some(({ id }) => id === language);
  }

  protected async copy(): Promise<void> {
    const text = this.content()();
    await this.document.defaultView?.navigator.clipboard.writeText(text);
    this.copied.set(true);
    setTimeout(() => this.copied.set(false), COPIED_MILLIS);
  }
}
