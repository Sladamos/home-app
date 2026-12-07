import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { CURRENT_MODULE, HomeAppModule } from './home-app-module';

const INSTALLED_MODULES = '/api/core/modules';

@Injectable({ providedIn: 'root' })
export class InstalledModulesService {
  private readonly http = inject(HttpClient);
  private readonly installedModules = signal<readonly HomeAppModule[]>([inject(CURRENT_MODULE)]);

  readonly modules = this.installedModules.asReadonly();

  load(): void {
    this.http.get<HomeAppModule[]>(INSTALLED_MODULES).subscribe({
      next: (modules) => this.installedModules.set(modules),
      error: () => undefined,
    });
  }
}
