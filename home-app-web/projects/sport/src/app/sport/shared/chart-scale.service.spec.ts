import { TestBed } from '@angular/core/testing';
import { ChartScaleService } from './chart-scale.service';

describe('ChartScaleService', () => {
  let chartScaleService: ChartScaleService;

  beforeEach(() => {
    chartScaleService = TestBed.inject(ChartScaleService);
  });

  it('rounds the range of weights to whole steps', () => {
    const range = chartScaleService.rangeOf([82.6, 86.5], false);

    expect(range).toEqual({ low: 82, high: 87, step: 1 });
    expect(chartScaleService.valuesOf(range)).toEqual([82, 83, 84, 85, 86, 87]);
  });

  it('starts bars from zero', () => {
    const range = chartScaleService.rangeOf([1500, 3200, 0], true);

    expect(range).toEqual({ low: 0, high: 4000, step: 1000 });
  });

  it('keeps a range when every value is the same', () => {
    expect(chartScaleService.rangeOf([120, 120], false)).toEqual({ low: 100, high: 150, step: 50 });
    expect(chartScaleService.rangeOf([0, 0], true)).toEqual({ low: 0, high: 0.25, step: 0.25 });
  });
});
