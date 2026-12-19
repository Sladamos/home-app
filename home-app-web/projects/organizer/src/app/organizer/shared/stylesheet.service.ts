import { DOCUMENT, Injectable, inject } from '@angular/core';

@Injectable({ providedIn: 'root' })
export class StylesheetService {
  private readonly document = inject(DOCUMENT);
  private readonly loaded = new Map<string, Promise<boolean>>();

  load(name: string): Promise<boolean> {
    const loading = this.loaded.get(name) ?? this.add(name);
    this.loaded.set(name, loading);
    return loading;
  }

  private add(name: string): Promise<boolean> {
    const link = this.document.createElement('link');
    link.rel = 'stylesheet';
    link.href = name;
    return new Promise((resolve) => {
      link.onload = () => resolve(true);
      link.onerror = () => {
        link.remove();
        this.loaded.delete(name);
        resolve(false);
      };
      this.document.head.append(link);
    });
  }
}
