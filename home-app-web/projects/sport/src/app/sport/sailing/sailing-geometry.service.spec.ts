import { TestBed } from '@angular/core/testing';
import { Waypoint } from '../data/sport-models';
import { SailingGeometryService } from './sailing-geometry.service';

const GDYNIA: Waypoint = { latitude: 54.5189, longitude: 18.555, name: 'Gdynia' };
const HEL: Waypoint = { latitude: 54.6083, longitude: 18.8011, name: 'Hel' };
const NORTH: Waypoint = { latitude: 55.5189, longitude: 18.555, name: '' };

describe('SailingGeometryService', () => {
  let sailingGeometryService: SailingGeometryService;

  beforeEach(() => {
    sailingGeometryService = TestBed.inject(SailingGeometryService);
  });

  it('measures one degree of latitude as 60 nautical miles', () => {
    expect(sailingGeometryService.miles([GDYNIA, NORTH])).toBeCloseTo(60, 0);
  });

  it('gives no miles for no or one point', () => {
    expect(sailingGeometryService.miles([])).toBe(0);
    expect(sailingGeometryService.miles([GDYNIA])).toBe(0);
  });

  it('gives every leg with its miles and the course it starts on', () => {
    const legs = sailingGeometryService.legs([GDYNIA, HEL, GDYNIA]);

    expect(legs.length).toBe(2);
    expect(legs[0].from).toBe(0);
    expect(legs[0].to).toBe(1);
    expect(legs[0].miles).toBeCloseTo(10.1, 1);
    expect(legs[0].course).toBe(58);
    expect(legs[1].course).toBe(238);
  });

  it('keeps the course within a full circle', () => {
    const west: Waypoint = { latitude: 54.5189, longitude: 18.0, name: '' };
    const south: Waypoint = { latitude: 54.0, longitude: 18.555, name: '' };

    expect(sailingGeometryService.legs([GDYNIA, NORTH])[0].course).toBe(0);
    expect(sailingGeometryService.legs([GDYNIA, south])[0].course).toBe(180);
    expect(sailingGeometryService.legs([GDYNIA, west])[0].course).toBe(270);
  });

  it('gives the average speed in knots only when there are hours', () => {
    expect(sailingGeometryService.knots(62, 10)).toBeCloseTo(6.2, 5);
    expect(sailingGeometryService.knots(62, null)).toBeNull();
    expect(sailingGeometryService.knots(62, 0)).toBeNull();
  });
});
