import { Flat, Requirement } from './flat-models';

export function flatNamed(name: string, change: Partial<Flat> = {}): Flat {
  return {
    id: name.toLowerCase(),
    name,
    link: '',
    contact: '',
    notes: '',
    costs: { rent: 2600, administration: 420, utilities: 260, deposit: 2600, commission: 0 },
    facts: { size: 48, rooms: 3, floor: 3, commuteMinutes: 22 },
    amenities: ['PETS', 'LIFT'],
    impressions: { bright: 5, quiet: 4, kitchen: 4 },
    status: 'SEEN',
    ratings: { mine: 0, partner: 0 },
    checks: {},
    photoIds: [],
    planned: false,
    ...change,
  };
}

export function requirementOf(
  criterion: Requirement['criterion'],
  change: Partial<Requirement> = {},
): Requirement {
  return { criterion, weight: 3, required: false, ...change };
}
