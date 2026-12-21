import { Injectable, inject } from '@angular/core';
import { Router } from '@angular/router';
import { ToastService } from '@home-app/shell';
import { FlatApiService } from '../data/flat-api.service';
import { Flat } from '../data/flat-models';
import { FlatService } from '../data/flat.service';
import { FlatSavingService } from '../shared/flat-saving.service';

@Injectable({ providedIn: 'root' })
export class FlatActionService {
  private readonly flatApiService = inject(FlatApiService);
  private readonly flatService = inject(FlatService);
  private readonly flatSavingService = inject(FlatSavingService);
  private readonly toastService = inject(ToastService);
  private readonly router = inject(Router);

  remove({ id, name }: Pick<Flat, 'id' | 'name'>, onRemoved: () => void): void {
    const removal = this.flatApiService.moveToTrash(id);
    this.flatSavingService.save(this.flatService.afterwards(removal), () => {
      onRemoved();
      void this.router.navigateByUrl('/');
      this.toastService.show({
        messageKey: 'flat.toast.removed',
        params: { name },
        undo: () => this.restore({ id, name }),
      });
    });
  }

  restore({ id, name }: Pick<Flat, 'id' | 'name'>): void {
    const restoring = this.flatApiService.restoreFromTrash(id);
    this.flatSavingService.save(this.flatService.afterwards(restoring), () =>
      this.toastService.show({ messageKey: 'flat.toast.restored', params: { name } }),
    );
  }

  emptyTrash(): void {
    const emptying = this.flatApiService.emptyTrash();
    this.flatSavingService.save(this.flatService.afterwards(emptying), () => undefined);
  }
}
