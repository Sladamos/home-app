import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { OrganizerNoteDrawingView } from '../../../api/organizer';
import { Stroke } from './drawing-models';

const DRAWINGS = '/api/organizer/note-drawings';

@Injectable({ providedIn: 'root' })
export class NoteDrawingService {
  private readonly httpClient = inject(HttpClient);
  private readonly known = new Map<string, readonly Stroke[]>();
  private readonly reading = new Map<string, Promise<readonly Stroke[]>>();
  private readonly unstored = new Set<string>();

  keep(strokes: readonly Stroke[]): string {
    const id = crypto.randomUUID();
    this.known.set(id, strokes);
    this.unstored.add(id);
    return id;
  }

  strokesOf(id: string): Promise<readonly Stroke[]> {
    const known = this.known.get(id);
    if (known) {
      return Promise.resolve(known);
    }
    const reading = this.reading.get(id) ?? this.read(id).finally(() => this.reading.delete(id));
    this.reading.set(id, reading);
    return reading;
  }

  async store(document: string): Promise<void> {
    const shown = [...this.unstored].filter((id) => document.includes(id));
    for (const id of shown) {
      const strokes = this.known.get(id);
      await firstValueFrom(this.httpClient.put(`${DRAWINGS}/${id}`, { strokes }));
      this.unstored.delete(id);
    }
  }

  private async read(id: string): Promise<readonly Stroke[]> {
    const reading = this.httpClient.get<OrganizerNoteDrawingView>(`${DRAWINGS}/${id}`);
    const { strokes } = await firstValueFrom(reading);
    this.known.set(id, strokes);
    return strokes;
  }
}
