import { HttpClient, HttpErrorResponse, HttpResponse } from '@angular/common/http';
import { DOCUMENT, Injectable, inject, signal } from '@angular/core';
import { LanguageService } from '../core/i18n/language.service';
import { ToastService } from '../core/toast/toast.service';
import { InstalledModulesService } from '../modules/installed-modules.service';

const BACKUP = '/api/core/backup';
const FAILED = 'settings.backup.failed';
const OFFLINE = 'settings.backup.offline';

interface IncompleteBackup {
  readonly moduleId?: string;
  readonly messageKey?: string;
}

@Injectable({ providedIn: 'root' })
export class WholeBackupService {
  private readonly http = inject(HttpClient);
  private readonly toastService = inject(ToastService);
  private readonly languageService = inject(LanguageService);
  private readonly installedModulesService = inject(InstalledModulesService);
  private readonly document = inject(DOCUMENT);
  private readonly downloading = signal(false);

  readonly busy = this.downloading.asReadonly();

  download(): void {
    this.downloading.set(true);
    this.http.get(BACKUP, { observe: 'response', responseType: 'blob' }).subscribe({
      next: (response) => this.save(response),
      error: (error: HttpErrorResponse) => void this.explain(error),
    });
  }

  private save(response: HttpResponse<Blob>): void {
    const disposition = response.headers.get('Content-Disposition') ?? '';
    const link = this.document.createElement('a');
    const url = URL.createObjectURL(response.body ?? new Blob());
    link.href = url;
    link.download = /filename="([^"]+)"/.exec(disposition)?.[1] ?? 'homeapp.zip';
    link.click();
    URL.revokeObjectURL(url);
    this.downloading.set(false);
    this.toastService.show({ messageKey: 'settings.backup.downloaded' });
  }

  private async explain(error: HttpErrorResponse): Promise<void> {
    const problem = await this.problemIn(error.error);
    this.downloading.set(false);
    if (!problem.moduleId) {
      this.toastService.show({ messageKey: OFFLINE });
      return;
    }
    const params = { module: this.nameOf(problem.moduleId) };
    this.toastService.show({ messageKey: problem.messageKey ?? FAILED, params });
  }

  private async problemIn(body: unknown): Promise<IncompleteBackup> {
    try {
      return body instanceof Blob ? (JSON.parse(await body.text()) as IncompleteBackup) : {};
    } catch {
      return {};
    }
  }

  private nameOf(moduleId: string): string {
    const module = this.installedModulesService.modules().find(({ id }) => id === moduleId);
    return module?.names[this.languageService.current()] ?? moduleId;
  }
}
