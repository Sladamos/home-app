import {
  ChangeDetectionStrategy,
  Component,
  DOCUMENT,
  computed,
  inject,
  linkedSignal,
  signal,
} from '@angular/core';
import { ConfirmService, SettingsBox, ToastService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { Observable } from 'rxjs';
import { FlatApiService } from '../data/flat-api.service';
import { FlatService } from '../data/flat.service';
import { FlatSavingService } from '../shared/flat-saving.service';

type Question = 'newCode' | 'takeBack' | 'disconnect';

@Component({
  selector: 'app-flat-sharing-box',
  imports: [SettingsBox, TranslocoDirective],
  templateUrl: './flat-sharing-box.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class FlatSharingBox {
  private readonly flatService = inject(FlatService);
  private readonly flatApiService = inject(FlatApiService);
  protected readonly flatSavingService = inject(FlatSavingService);
  private readonly confirmService = inject(ConfirmService);
  private readonly toastService = inject(ToastService);
  private readonly document = inject(DOCUMENT);

  protected readonly sharing = this.flatService.sharing;
  protected readonly own = computed(() => this.sharing().state === 'OWN');
  protected readonly name = linkedSignal(() => this.sharing().myName ?? '');
  protected readonly code = signal('');
  protected readonly newCode = signal('');
  protected readonly nameMissing = signal(false);
  protected readonly codeMissing = signal(false);

  protected typeName(name: string): void {
    this.name.set(name);
    this.nameMissing.set(false);
  }

  protected typeCode(code: string): void {
    this.code.set(code);
    this.codeMissing.set(false);
  }

  protected invite(): void {
    if (!this.hasName()) {
      return;
    }
    if (this.sharing().invited) {
      this.ask('newCode', () => this.createCode());
    } else {
      this.createCode();
    }
  }

  protected connect(): void {
    const code = this.code().trim();
    this.codeMissing.set(!code);
    if (this.hasName() && code) {
      this.change(this.flatApiService.connect({ name: this.name().trim(), code }));
    }
  }

  protected takeBack(): void {
    this.ask('takeBack', () => this.change(this.flatApiService.takeInvitationBack()));
  }

  protected disconnect(): void {
    this.ask('disconnect', () => this.change(this.flatApiService.disconnect()));
  }

  protected async copy(): Promise<void> {
    const { navigator } = this.document.defaultView ?? {};
    const copied = await navigator?.clipboard.writeText(this.newCode()).then(
      () => true,
      () => false,
    );
    this.toastService.show({
      messageKey: copied ? 'flat.sharing.copied' : 'flat.sharing.notCopied',
    });
  }

  private hasName(): boolean {
    const given = this.name().trim() !== '';
    this.nameMissing.set(!given);
    return given;
  }

  private createCode(): void {
    let code = '';
    const invitation = new Observable<void>((subscriber) =>
      this.flatApiService.invite(this.name().trim()).subscribe({
        next: (created) => (code = created),
        error: (problem: unknown) => subscriber.error(problem),
        complete: () => subscriber.complete(),
      }),
    );
    this.flatSavingService.save(invitation, () => {
      this.newCode.set(code);
      this.flatService.load();
    });
  }

  private change(change: Observable<unknown>): void {
    this.flatSavingService.save(change, () => {
      this.code.set('');
      this.newCode.set('');
      this.flatService.load();
    });
  }

  private ask(question: Question, onConfirm: () => void): void {
    this.confirmService.ask({
      titleKey: `flat.sharing.ask.${question}.title`,
      textKey: `flat.sharing.ask.${question}.text`,
      cancelKey: 'app.cancel',
      confirmKey: `flat.sharing.ask.${question}.ok`,
      danger: true,
      onConfirm,
    });
  }
}
