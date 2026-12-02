import { Injectable, TemplateRef, signal } from '@angular/core';

@Injectable({ providedIn: 'root' })
export class HeaderToolsService {
  private readonly shownTools = signal<TemplateRef<unknown> | null>(null);

  readonly tools = this.shownTools.asReadonly();

  show(tools: TemplateRef<unknown>): void {
    this.shownTools.set(tools);
  }

  hide(tools: TemplateRef<unknown>): void {
    if (this.shownTools() === tools) {
      this.shownTools.set(null);
    }
  }
}
