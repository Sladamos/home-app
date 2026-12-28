import { TestBed } from '@angular/core/testing';
import { TrailGpxService } from './trail-gpx.service';

describe('TrailGpxService', () => {
  let trailGpxService: TrailGpxService;

  beforeEach(() => {
    trailGpxService = TestBed.inject(TrailGpxService);
  });

  it('writes a GPX 1.1 track with heights where they are known', () => {
    const gpx = trailGpxService.write('Rysy & <Mięguszowiecki>', [
      { latitude: 49.1795, longitude: 20.0881, elevation: 2499 },
      { latitude: 49.18, longitude: 20.09, elevation: null },
    ]);

    expect(gpx).toContain('<gpx version="1.1"');
    expect(gpx).toContain('<name>Rysy &amp; &lt;Mięguszowiecki&gt;</name>');
    expect(gpx).toContain('<trkpt lat="49.179500" lon="20.088100"><ele>2499.0</ele></trkpt>');
    expect(gpx).toContain('<trkpt lat="49.180000" lon="20.090000"></trkpt>');
  });

  it('names the file after the trail without characters files cannot hold', () => {
    expect(trailGpxService.fileName(' Giewont: z Kuźnic / Hala ', 'trasa')).toBe(
      'Giewont z Kuźnic Hala.gpx',
    );
    expect(trailGpxService.fileName('  ', 'trasa')).toBe('trasa.gpx');
  });
});
