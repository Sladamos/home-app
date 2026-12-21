import { randomUUID } from 'node:crypto';
import { APIRequestContext, Locator, Page, expect } from '@playwright/test';

export const API = '/api/flat';

export interface FlatDetails {
  readonly status?: 'NEW' | 'VISIT' | 'SEEN' | 'CHOSEN' | 'REJECTED';
  readonly visitAt?: string;
  readonly amenities?: readonly string[];
  readonly costs?: Readonly<Record<string, number>>;
  readonly facts?: Readonly<Record<string, number>>;
  readonly impressions?: Readonly<Record<string, number>>;
}

const COSTS = { rent: 2600, administration: 420, utilities: 260, deposit: 2600, commission: 0 };
const FACTS = { size: 48, rooms: 3, floor: 3, commuteMinutes: 22 };
const IMPRESSIONS = { bright: 4, quiet: 4, kitchen: 4 };

export class Flats {
  constructor(
    private readonly page: Page,
    private readonly request: APIRequestContext,
  ) {}

  async open(address = ''): Promise<void> {
    await this.page.goto(`/flat/${address}`);
    await expect(this.page.getByTestId('flat-main')).toBeVisible();
  }

  async keep(name: string, details: FlatDetails = {}): Promise<string> {
    const id = randomUUID();
    const response = await this.request.put(`${API}/flats/${id}`, {
      data: {
        name,
        status: details.status ?? 'NEW',
        visitAt: details.visitAt,
        amenities: details.amenities ?? ['PETS'],
        costs: { ...COSTS, ...details.costs },
        facts: { ...FACTS, ...details.facts },
        impressions: { ...IMPRESSIONS, ...details.impressions },
      },
    });
    expect(response.ok(), await response.text()).toBe(true);
    return id;
  }

  card(name: string): Locator {
    return this.page.getByTestId('flat-card').filter({ hasText: name });
  }

  item(name: string): Locator {
    return this.page.getByTestId('plan-item').and(this.page.locator(`[data-name="${name}"]`));
  }

  async planSaved(): Promise<void> {
    await expect(this.page.getByTestId('save-state')).toHaveText('Zapisane');
  }
}
