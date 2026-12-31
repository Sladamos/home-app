import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { AppIcon } from '../app-icon';
import { ConfirmService } from '../core/confirm/confirm.service';
import { LanguageService } from '../core/i18n/language.service';
import { SettingsBox } from '../settings/settings-box';
import { GuestView } from './guest-models';
import { GuestsService } from './guests.service';

@Component({
  selector: 'app-guests-page',
  imports: [AppIcon, SettingsBox, TranslocoDirective],
  templateUrl: './guests-page.html',
  styleUrl: './guests-page.css',
  host: { '(window:beforeunload)': 'warnBeforeUnload($event)' },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class GuestsPage implements OnInit {
  protected readonly guestsService = inject(GuestsService);
  protected readonly languageService = inject(LanguageService);
  private readonly confirmService = inject(ConfirmService);
  protected readonly hostNameDraft = signal<string | null>(null);
  protected readonly adding = signal(false);
  protected readonly newName = signal('');
  protected readonly newModules = signal<readonly string[]>([]);
  protected readonly hostCode = signal('');
  protected readonly copied = signal(false);

  ngOnInit(): void {
    this.guestsService.load();
  }

  protected hostNameShown(): string {
    return this.hostNameDraft() ?? this.guestsService.hostName() ?? '';
  }

  protected hostNameChanged(): boolean {
    const draft = this.hostNameDraft();
    return (
      draft !== null &&
      draft.trim() !== '' &&
      draft.trim() !== (this.guestsService.hostName() ?? '')
    );
  }

  protected typeHostName(event: Event): void {
    this.hostNameDraft.set((event.target as HTMLInputElement).value);
  }

  protected saveHostName(): void {
    const draft = this.hostNameDraft();
    if (draft !== null && this.hostNameChanged()) {
      this.guestsService.nameHost(draft);
      this.hostNameDraft.set(null);
    }
  }

  protected startAdding(): void {
    this.newName.set('');
    this.newModules.set([]);
    this.adding.set(true);
  }

  protected typeName(event: Event): void {
    this.newName.set((event.target as HTMLInputElement).value);
  }

  protected toggleNewModule(moduleId: string): void {
    this.newModules.update((modules) =>
      modules.includes(moduleId)
        ? modules.filter((module) => module !== moduleId)
        : [...modules, moduleId],
    );
  }

  protected saveGuest(): void {
    if (this.newName().trim()) {
      this.guestsService.add(this.newName(), this.newModules(), () => this.adding.set(false));
    }
  }

  protected cancelAdding(): void {
    if (!this.addingDirty()) {
      this.adding.set(false);
      return;
    }
    this.confirmService.ask({
      titleKey: 'guests.discard.title',
      textKey: 'guests.discard.text',
      cancelKey: 'guests.discard.stay',
      confirmKey: 'guests.discard.ok',
      danger: true,
      onConfirm: () => this.adding.set(false),
    });
  }

  protected changeShare(guest: GuestView, moduleId: string, event: Event): void {
    const moduleSwitch = event.target as HTMLInputElement;
    const shared = moduleSwitch.checked;
    moduleSwitch.checked = guest.modules.includes(moduleId);
    this.guestsService.share(guest, moduleId, shared);
  }

  protected typeCode(event: Event): void {
    this.hostCode.set((event.target as HTMLTextAreaElement).value);
  }

  protected connect(): void {
    if (this.hostCode().trim()) {
      this.guestsService.connect(this.hostCode(), () => this.hostCode.set(''));
    }
  }

  protected copyCode(code: string): void {
    void navigator.clipboard?.writeText(code).then(() => this.copied.set(true));
  }

  protected hideCode(): void {
    this.copied.set(false);
    this.guestsService.hideCode();
  }

  protected moduleName(moduleId: string): string {
    const module = this.guestsService.modules().find((shareable) => shareable.id === moduleId);
    return module ? module.names[this.languageService.current()] : moduleId;
  }

  protected warnBeforeUnload(event: BeforeUnloadEvent): void {
    if (this.addingDirty() || this.hostCode().trim() || this.hostNameChanged()) {
      event.preventDefault();
    }
  }

  private addingDirty(): boolean {
    return this.adding() && (this.newName().trim() !== '' || this.newModules().length > 0);
  }
}
