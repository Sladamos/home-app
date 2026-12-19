import {
  ChangeDetectionStrategy,
  Component,
  OnDestroy,
  inject,
  model,
  signal,
} from '@angular/core';
import { AppIcon, ToastService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { PhotoFileService } from '../shared/photo-file.service';
import { DraftPhoto } from './equipment-models';

@Component({
  selector: 'app-photo-field',
  imports: [AppIcon, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      @if (value(); as photo) {
        <div class="photo-field chosen" data-testid="draft-photo">
          <img alt="" [src]="photo.url" />
          <button
            type="button"
            class="remove-proof"
            data-testid="remove-photo"
            [attr.aria-label]="t('organizer.equipment.removePhoto')"
            [attr.title]="t('organizer.equipment.removePhoto')"
            (click)="value.set(null)"
          >
            <app-icon name="close" />
          </button>
        </div>
      } @else {
        <button
          type="button"
          class="photo-field"
          data-testid="add-photo"
          [disabled]="preparing()"
          (click)="chosen.click()"
        >
          <app-icon name="plus" />
          {{ t(preparing() ? 'organizer.proof.preparing' : 'organizer.equipment.addPhoto') }}
        </button>
      }
      <input
        #chosen
        type="file"
        accept="image/*"
        hidden
        data-testid="photo-file"
        [attr.aria-label]="t('organizer.equipment.addPhoto')"
        (change)="choose(chosen)"
      />
    </ng-container>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PhotoField implements OnDestroy {
  private readonly photoFileService = inject(PhotoFileService);
  private readonly toastService = inject(ToastService);

  readonly value = model.required<DraftPhoto | null>();
  readonly preparing = signal(false);
  private readonly addresses: string[] = [];
  private destroyed = false;

  ngOnDestroy(): void {
    this.destroyed = true;
    this.addresses.forEach((url) => URL.revokeObjectURL(url));
  }

  protected choose(input: HTMLInputElement): void {
    const file = input.files?.[0];
    input.value = '';
    if (file) {
      void this.add(file);
    }
  }

  async add(file: File): Promise<void> {
    this.preparing.set(true);
    const content = await this.photoFileService.jpegOf(file);
    if (this.destroyed) {
      return;
    }
    this.preparing.set(false);
    if (!content) {
      const params = { name: file.name };
      this.toastService.show({ messageKey: 'organizer.equipment.photoUnreadable', params });
      return;
    }
    const url = URL.createObjectURL(content);
    this.addresses.push(url);
    this.value.set({ id: crypto.randomUUID(), url, content });
  }
}
