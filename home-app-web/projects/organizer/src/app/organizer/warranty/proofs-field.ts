import {
  ChangeDetectionStrategy,
  Component,
  OnDestroy,
  computed,
  inject,
  model,
  signal,
} from '@angular/core';
import { AppIcon, ToastService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { ProofFileService } from './proof-file.service';
import { DraftProof } from './warranty-models';

@Component({
  selector: 'app-proofs-field',
  imports: [AppIcon, TranslocoDirective],
  template: `
    <div
      class="drop-zone"
      data-testid="proofs"
      [class.over]="hovered()"
      (dragover)="hovered.set(true)"
      (dragleave)="hovered.set(false)"
      (drop)="drop($event)"
      *transloco="let t"
    >
      @for (proof of value(); track proof.id) {
        <div class="proof" data-testid="draft-proof">
          @if (proof.kind === 'JPEG') {
            <img [src]="proof.url" [alt]="proof.name" />
          } @else {
            <app-icon name="file" /><span>{{ proof.name }}</span>
          }
          <button
            type="button"
            class="remove-proof"
            data-testid="remove-proof"
            [attr.aria-label]="t('organizer.proof.remove', { name: proof.name })"
            [attr.title]="t('organizer.proof.remove', { name: proof.name })"
            (click)="remove(proof)"
          >
            <app-icon name="close" />
          </button>
        </div>
      }
      <button
        type="button"
        class="proof add"
        data-testid="add-proof"
        [disabled]="preparing()"
        (click)="files.click()"
      >
        <app-icon name="plus" />
        <span>{{ t(preparing() ? 'organizer.proof.preparing' : 'organizer.proof.add') }}</span>
      </button>
      <input
        #files
        type="file"
        accept="image/*,application/pdf"
        multiple
        hidden
        data-testid="proof-files"
        [attr.aria-label]="t('organizer.proof.add')"
        (change)="choose(files)"
      />
    </div>
  `,
  host: {
    '(document:dragover)': '$event.preventDefault()',
    '(document:drop)': '$event.preventDefault()',
  },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ProofsField implements OnDestroy {
  private readonly proofFileService = inject(ProofFileService);
  private readonly toastService = inject(ToastService);

  readonly value = model.required<readonly DraftProof[]>();
  protected readonly hovered = signal(false);
  private readonly waiting = signal(0);
  readonly preparing = computed(() => this.waiting() > 0);
  private readonly prepared: DraftProof[] = [];
  private destroyed = false;

  ngOnDestroy(): void {
    this.destroyed = true;
    this.prepared.forEach((proof) => this.proofFileService.forget(proof));
  }

  protected choose(input: HTMLInputElement): void {
    const files = [...(input.files ?? [])];
    input.value = '';
    void this.add(files);
  }

  protected drop(event: DragEvent): void {
    event.preventDefault();
    this.hovered.set(false);
    void this.add([...(event.dataTransfer?.files ?? [])]);
  }

  protected remove(removed: DraftProof): void {
    this.value.update((proofs) => proofs.filter(({ id }) => id !== removed.id));
  }

  private async add(files: readonly File[]): Promise<void> {
    this.waiting.update((waiting) => waiting + 1);
    for (const file of files) {
      const proof = await this.proofFileService.proofOf(file);
      if (this.destroyed) {
        if (proof) {
          this.proofFileService.forget(proof);
        }
        return;
      }
      if (proof) {
        this.prepared.push(proof);
        this.value.update((proofs) => [...proofs, proof]);
      } else {
        const params = { name: file.name };
        this.toastService.show({ messageKey: 'organizer.proof.unreadable', params });
      }
    }
    this.waiting.update((waiting) => waiting - 1);
  }
}
