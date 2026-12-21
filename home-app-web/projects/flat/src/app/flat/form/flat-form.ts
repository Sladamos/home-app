import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  ElementRef,
  computed,
  inject,
  input,
  linkedSignal,
  signal,
  viewChild,
} from '@angular/core';
import { Router } from '@angular/router';
import { AppIcon, DateField, TimeField, ToastService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { concat } from 'rxjs';
import { FlatApiService } from '../data/flat-api.service';
import { AMENITIES, Amenity, IMPRESSIONS, Impression } from '../data/flat-models';
import { FlatService } from '../data/flat.service';
import { DotsField } from '../shared/dots-field';
import { FlatModal } from '../shared/flat-modal';
import { FlatSavingService } from '../shared/flat-saving.service';
import { PhotoFileService } from '../shared/photo-file.service';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';
import { FlatActionService } from './flat-action.service';
import { FlatDialogService } from './flat-dialog.service';
import {
  COST_FIELDS,
  DraftField,
  FACT_FIELDS,
  FlatDraft,
  FlatDraftService,
} from './flat-draft.service';

interface FormPhoto {
  readonly id: string;
  readonly url: string;
  readonly file: Blob | null;
}

@Component({
  selector: 'app-flat-form',
  imports: [AppIcon, DateField, DotsField, FlatModal, TimeField, TranslocoDirective],
  templateUrl: './flat-form.html',
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class FlatForm {
  private readonly flatService = inject(FlatService);
  private readonly flatApiService = inject(FlatApiService);
  private readonly flatDraftService = inject(FlatDraftService);
  private readonly flatDialogService = inject(FlatDialogService);
  private readonly flatActionService = inject(FlatActionService);
  protected readonly flatSavingService = inject(FlatSavingService);
  private readonly photoFileService = inject(PhotoFileService);
  private readonly unsavedChangesService = inject(UnsavedChangesService);
  private readonly toastService = inject(ToastService);
  private readonly router = inject(Router);

  readonly flatId = input.required<string | null>();

  private readonly nameField = viewChild<ElementRef<HTMLInputElement>>('name');
  private readonly newId = crypto.randomUUID();
  private readonly pictures: string[] = [];
  protected readonly longFields = ['link', 'contact'] as const;
  protected readonly costFields = COST_FIELDS;
  protected readonly factFields = FACT_FIELDS;
  protected readonly amenities = AMENITIES;
  protected readonly impressions = IMPRESSIONS;

  private readonly flat = linkedSignal<string | null, ReturnType<FlatService['flatOf']>>({
    source: this.flatId,
    computation: (id) => this.flatService.flatOf(id),
  });
  private readonly start = computed(() => this.flatDraftService.draftOf(this.flat() ?? null));
  protected readonly draft = linkedSignal(() => this.start());
  private readonly startPhotos = computed<readonly FormPhoto[]>(() =>
    (this.flat()?.photoIds ?? []).map((id) => ({ id, url: `/api/flat/photos/${id}`, file: null })),
  );
  protected readonly photos = linkedSignal(() => this.startPhotos());
  private readonly checked = signal(false);
  protected readonly problems = computed(() =>
    this.checked() ? this.flatDraftService.problemsOf(this.draft()) : {},
  );
  protected readonly changed = computed(
    () =>
      JSON.stringify(this.draft()) !== JSON.stringify(this.start()) ||
      this.photos() !== this.startPhotos(),
  );

  constructor() {
    inject(DestroyRef).onDestroy(() => this.pictures.forEach((url) => URL.revokeObjectURL(url)));
  }

  protected type(field: DraftField, event: Event): void {
    this.change({ [field]: (event.target as HTMLInputElement).value });
  }

  protected change(change: Partial<FlatDraft>): void {
    this.draft.update((draft) => ({ ...draft, ...change }));
  }

  protected toggle(amenity: Amenity): void {
    const { amenities } = this.draft();
    this.change({
      amenities: AMENITIES.filter((known) =>
        known === amenity ? !amenities.includes(known) : amenities.includes(known),
      ),
    });
  }

  protected judge(impression: Impression, value: number): void {
    this.change({ impressions: { ...this.draft().impressions, [impression]: value } });
  }

  protected async addPhotos(event: Event): Promise<void> {
    const input = event.target as HTMLInputElement;
    const files = [...(input.files ?? [])];
    input.value = '';
    for (const file of files) {
      const jpeg = await this.photoFileService.jpegOf(file);
      if (jpeg) {
        const url = URL.createObjectURL(jpeg);
        this.pictures.push(url);
        const photo = { id: crypto.randomUUID(), url, file: jpeg };
        this.photos.update((photos) => [...photos, photo]);
      } else {
        this.toastService.show({
          messageKey: 'flat.photo.unreadable',
          params: { name: file.name },
        });
      }
    }
  }

  protected removePhoto(id: string): void {
    this.photos.update((photos) => photos.filter((photo) => photo.id !== id));
  }

  protected save(event: Event): void {
    event.preventDefault();
    this.checked.set(true);
    const problems = this.flatDraftService.problemsOf(this.draft());
    if (Object.keys(problems).length > 0) {
      if (problems.name) {
        this.nameField()?.nativeElement.focus();
      }
      return;
    }
    const flat = this.flat() ?? null;
    const id = flat?.id ?? this.newId;
    const request = this.flatDraftService.requestOf(this.draft(), flat);
    const saving = concat(
      this.flatApiService.saveFlat(id, request),
      ...this.addedPhotos(id),
      ...this.removedPhotos(),
    );
    this.flatSavingService.save(this.flatService.afterwards(saving), () => {
      this.flatDialogService.close();
      if (!flat) {
        void this.router.navigate(['/flats', id]);
      }
    });
  }

  protected remove(): void {
    const flat = this.flat();
    if (flat) {
      this.flatActionService.remove(flat, () => this.flatDialogService.close());
    }
  }

  protected leave(): void {
    this.unsavedChangesService.leave(this.changed(), () => this.flatDialogService.close());
  }

  private addedPhotos(flatId: string) {
    return this.photos().flatMap(({ id, file }) =>
      file ? [this.flatApiService.addPhoto({ id, flatId, purpose: 'GALLERY', file })] : [],
    );
  }

  private removedPhotos() {
    const kept = this.photos().map(({ id }) => id);
    return this.startPhotos()
      .filter(({ id }) => !kept.includes(id))
      .map(({ id }) => this.flatApiService.removePhoto(id));
  }
}
