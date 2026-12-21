import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  input,
  linkedSignal,
} from '@angular/core';
import { RouterLink } from '@angular/router';
import { AppIcon, ToastService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { concat } from 'rxjs';
import { FlatApiService } from '../data/flat-api.service';
import { FLAT_STATUSES, FlatStatus, VISIT_QUESTIONS, VisitAnswer } from '../data/flat-models';
import { FlatService } from '../data/flat.service';
import { FlatDialogService } from '../form/flat-dialog.service';
import { FlatScoreService } from '../score/flat-score.service';
import { FlatStars } from '../score/flat-stars';
import { FlatTextService } from '../score/flat-text.service';
import { ScoreRing } from '../score/score-ring';
import { FlatSavingService } from '../shared/flat-saving.service';
import { PhotoFileService } from '../shared/photo-file.service';
import { FlatNotesService } from './flat-notes.service';

const PEOPLE = 2;
const WHOLE = 100;

@Component({
  selector: 'app-flat-page',
  imports: [AppIcon, FlatStars, RouterLink, ScoreRing, TranslocoDirective],
  templateUrl: './flat-page.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class FlatPage {
  private readonly flatService = inject(FlatService);
  private readonly flatApiService = inject(FlatApiService);
  private readonly flatScoreService = inject(FlatScoreService);
  private readonly photoFileService = inject(PhotoFileService);
  private readonly toastService = inject(ToastService);
  protected readonly flatSavingService = inject(FlatSavingService);
  protected readonly flatDialogService = inject(FlatDialogService);
  protected readonly flatNotesService = inject(FlatNotesService);
  protected readonly flatTextService = inject(FlatTextService);

  readonly id = input.required<string>();

  protected readonly statuses = FLAT_STATUSES;
  protected readonly flat = computed(() => this.flatService.flatOf(this.id()));
  private readonly photoNumber = linkedSignal({ source: this.id, computation: () => 0 });
  protected readonly shownPhoto = computed(() =>
    Math.min(this.photoNumber(), Math.max(0, (this.flat()?.photoIds.length ?? 0) - 1)),
  );
  protected readonly broken = computed(() => {
    const flat = this.flat();
    return flat ? this.flatScoreService.brokenOf(flat) : [];
  });
  protected readonly criteria = computed(() => {
    const flat = this.flat();
    return flat
      ? this.flatService
          .requirements()
          .filter(({ weight }) => weight > 0)
          .map(({ criterion }) => ({
            criterion,
            percent: Math.round((this.flatScoreService.valueOf(flat, criterion) ?? 0) * WHOLE),
            text: this.flatTextService.value(flat, criterion),
            broken: this.broken().includes(criterion),
          }))
      : [];
  });
  protected readonly costs = computed(() => {
    const flat = this.flat();
    if (!flat) {
      return null;
    }
    const { rent, administration, utilities, commission } = flat.costs;
    const monthly = this.flatScoreService.monthlyCost(flat);
    return {
      monthly: this.flatTextService.money(monthly),
      perPerson: this.flatTextService.money(monthly / PEOPLE),
      start: this.flatTextService.money(this.flatScoreService.startCost(flat)),
      commission,
      parts: [
        { name: 'rent', amount: rent },
        { name: 'administration', amount: administration },
        { name: 'utilities', amount: utilities },
      ],
    };
  });
  protected readonly advantages = computed(() => {
    const flat = this.flat();
    return flat ? this.flatTextService.advantages(flat) : [];
  });
  protected readonly remarks = computed(() => [
    ...this.questionsAnswered('BAD'),
    ...this.questionsAnswered('WARNING'),
  ]);
  protected readonly checked = computed(() => Object.keys(this.flat()?.checks ?? {}).length > 0);

  mayLeave(): Promise<boolean> {
    return this.flatNotesService.mayLeave();
  }

  protected showPhoto(number: number): void {
    this.photoNumber.set(number);
  }

  protected changeStatus(event: Event): void {
    const status = (event.target as HTMLSelectElement).value as FlatStatus;
    this.flatService.changeStatus(this.id(), status);
  }

  protected async addPhotos(event: Event): Promise<void> {
    const input = event.target as HTMLInputElement;
    const files = [...(input.files ?? [])];
    const flatId = this.id();
    input.value = '';
    const jpegs = await Promise.all(files.map((file) => this.photoFileService.jpegOf(file)));
    const unreadable = files.find((_, position) => jpegs[position] === null);
    const uploads = jpegs
      .filter((jpeg) => jpeg !== null)
      .map((file) =>
        this.flatApiService.addPhoto({ id: crypto.randomUUID(), flatId, purpose: 'GALLERY', file }),
      );
    if (uploads.length > 0) {
      const before = this.flat()?.photoIds.length ?? 0;
      this.flatSavingService.save(this.flatService.afterwards(concat(...uploads)), () =>
        this.showPhoto(before),
      );
    }
    if (unreadable) {
      const { name } = unreadable;
      this.toastService.show({ messageKey: 'flat.photo.unreadable', params: { name } });
    }
  }

  private questionsAnswered(answer: VisitAnswer) {
    const checks = this.flat()?.checks ?? {};
    return VISIT_QUESTIONS.filter((question) => checks[question] === answer).map((question) => ({
      question,
      answer,
    }));
  }
}
