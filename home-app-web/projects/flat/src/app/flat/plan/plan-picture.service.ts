import { Injectable, inject } from '@angular/core';
import { ToastService } from '@home-app/shell';
import { FlatApiService } from '../data/flat-api.service';
import { FlatSavingService } from '../shared/flat-saving.service';
import { PhotoFileService } from '../shared/photo-file.service';
import { PlanEditorService } from './plan-editor.service';
import { PlanToolService } from './plan-tool.service';

const FIRST_WIDTH = 900;

/** A floor plan from an advert lies under the plan, so rooms can be drawn over it. */
@Injectable({ providedIn: 'root' })
export class PlanPictureService {
  private readonly flatApiService = inject(FlatApiService);
  private readonly flatSavingService = inject(FlatSavingService);
  private readonly photoFileService = inject(PhotoFileService);
  private readonly planEditorService = inject(PlanEditorService);
  private readonly planToolService = inject(PlanToolService);
  private readonly toastService = inject(ToastService);

  async trace(flatId: string, file: File): Promise<void> {
    const jpeg = await this.photoFileService.jpegOf(file);
    if (!jpeg) {
      this.toastService.show({
        messageKey: 'flat.photo.unreadable',
        params: { name: file.name },
      });
      return;
    }
    const { width, height } = await createImageBitmap(jpeg);
    const id = crypto.randomUUID();
    const upload = this.flatApiService.addPhoto({
      id,
      flatId,
      purpose: 'FLOOR_PLAN',
      file: jpeg,
    });
    this.flatSavingService.save(upload, () => {
      const area = { x: 0, y: 0, width: FIRST_WIDTH, length: (height / width) * FIRST_WIDTH };
      const layout = this.planEditorService.layout();
      this.planToolService.use('rooms');
      this.planToolService.take('SCALE');
      this.planEditorService.change({ ...layout, picture: { photoId: id, area, shown: true } });
    });
  }

  toggle(): void {
    const { picture, ...layout } = this.planEditorService.layout();
    if (picture) {
      this.planEditorService.change({ ...layout, picture: { ...picture, shown: !picture.shown } });
    }
  }

  remove(): void {
    const { rooms, openings, items } = this.planEditorService.layout();
    this.planToolService.take(null);
    this.planEditorService.change({ rooms, openings, items });
  }
}
