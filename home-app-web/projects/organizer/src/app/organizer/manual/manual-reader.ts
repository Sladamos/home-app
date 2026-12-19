import { A11yModule } from '@angular/cdk/a11y';
import {
  ChangeDetectionStrategy,
  Component,
  DOCUMENT,
  DestroyRef,
  ElementRef,
  afterNextRender,
  computed,
  inject,
  input,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { AppIcon } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { Observable } from 'rxjs';
import { Equipment } from '../equipment/equipment-models';
import { EquipmentService } from '../equipment/equipment.service';
import { messageKeyOf } from '../shared/problem-message';
import { ManualContentsService } from './manual-contents.service';
import { ManualFileService } from './manual-file.service';
import { ManualReadingService } from './manual-reading.service';
import { ManualTextService } from './manual-text.service';

const NOT_PDF = 'organizer.manual.notPdf';
const UNREADABLE = 'organizer.manual.unreadable';
const ROOM_FOR_CONTENTS = '(min-width: 821px)';

@Component({
  selector: 'app-manual-reader',
  imports: [A11yModule, AppIcon, TranslocoDirective],
  providers: [ManualReadingService],
  templateUrl: './manual-reader.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ManualReader {
  private readonly equipmentService = inject(EquipmentService);
  private readonly manualContentsService = inject(ManualContentsService);
  private readonly manualFileService = inject(ManualFileService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly document = inject(DOCUMENT);
  protected readonly manualReadingService = inject(ManualReadingService);
  protected readonly manualTextService = inject(ManualTextService);

  readonly equipment = input.required<Equipment>();
  readonly closed = output();

  private readonly pages = viewChild.required<ElementRef<HTMLDivElement>>('pages');
  private readonly searched = viewChild<ElementRef<HTMLInputElement>>('searched');

  protected readonly notPdf = NOT_PDF;
  protected readonly reading = signal(false);
  protected readonly downloading = signal(false);
  protected readonly problem = signal('');
  protected readonly contentsShown = signal(this.hasRoomForContents());
  protected readonly host = computed(() => {
    const { link } = this.equipment().manual;
    return link && this.manualTextService.host(link);
  });
  protected readonly shownChapter = computed(() => {
    const chapters = this.manualReadingService.chapters();
    return this.manualContentsService.chapterOn(chapters, this.manualReadingService.page());
  });

  constructor() {
    afterNextRender(() => this.start());
  }

  protected start(): void {
    const { id, manual } = this.equipment();
    this.problem.set('');
    if (manual.fileName) {
      void this.show();
      return;
    }
    this.downloading.set(true);
    this.prepare(this.equipmentService.downloadManual(id));
  }

  protected showChapter(page: number): void {
    this.manualReadingService.showPage(page);
    this.contentsShown.set(this.hasRoomForContents());
  }

  protected startSearch(event: Event): void {
    const field = this.searched();
    if (field) {
      event.preventDefault();
      field.nativeElement.select();
    }
  }

  protected closeByKey(event: Event): void {
    event.preventDefault();
    this.closed.emit();
  }

  protected choose(input: HTMLInputElement): void {
    const file = input.files?.[0];
    input.value = '';
    this.add(file);
  }

  protected drop(event: DragEvent): void {
    event.preventDefault();
    if (this.problem()) {
      this.add(event.dataTransfer?.files[0]);
    }
  }

  private add(file: File | undefined): void {
    const manual = file && this.manualFileService.manualOf(file);
    if (manual) {
      this.problem.set('');
      this.prepare(this.equipmentService.addManual(this.equipment().id, manual));
    }
  }

  private prepare(preparing: Observable<void>): void {
    preparing.subscribe({
      complete: () => void this.show(),
      error: (problem: unknown) => {
        this.downloading.set(false);
        this.problem.set(messageKeyOf(problem));
      },
    });
  }

  private async show(): Promise<void> {
    this.downloading.set(false);
    if (this.destroyRef.destroyed) {
      return;
    }
    const url = this.equipmentService.manualUrl(this.equipment().id);
    try {
      await this.manualReadingService.open(this.pages().nativeElement, url);
      this.reading.set(true);
    } catch {
      this.problem.set(UNREADABLE);
    }
  }

  private hasRoomForContents(): boolean {
    return !!this.document.defaultView?.matchMedia(ROOM_FOR_CONTENTS).matches;
  }
}
