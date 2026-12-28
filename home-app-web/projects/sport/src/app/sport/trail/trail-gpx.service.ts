import { Injectable } from '@angular/core';
import { TrackPoint } from '../data/sport-models';

const SPECIAL = /[<>&"']/g;
const ESCAPED: Readonly<Record<string, string>> = {
  '<': '&lt;',
  '>': '&gt;',
  '&': '&amp;',
  '"': '&quot;',
  "'": '&apos;',
};

@Injectable({ providedIn: 'root' })
export class TrailGpxService {
  write(name: string, points: readonly TrackPoint[]): string {
    const lines = points.map((point) => this.pointOf(point)).join('\n');
    return (
      '<?xml version="1.0" encoding="UTF-8"?>\n' +
      '<gpx version="1.1" creator="HomeApp" xmlns="http://www.topografix.com/GPX/1/1">\n' +
      `<trk><name>${this.escaped(name)}</name><trkseg>\n${lines}\n</trkseg></trk>\n</gpx>\n`
    );
  }

  fileName(name: string, fallback: string): string {
    const cleaned = name
      .trim()
      .replace(/[\\/:*?"<>|]+/g, ' ')
      .replace(/\s+/g, ' ')
      .trim();
    return `${cleaned || fallback}.gpx`;
  }

  private pointOf(point: TrackPoint): string {
    const position = `<trkpt lat="${point.latitude.toFixed(6)}" lon="${point.longitude.toFixed(6)}">`;
    const height = point.elevation === null ? '' : `<ele>${point.elevation.toFixed(1)}</ele>`;
    return `${position}${height}</trkpt>`;
  }

  private escaped(text: string): string {
    return text.replace(SPECIAL, (character) => ESCAPED[character]);
  }
}
