import { APIRequestContext, Locator, Page, expect } from '@playwright/test';

const API = '/api/trips';

export interface PlannedTrip {
  readonly id: string;
  readonly days: readonly string[];
}

export class TripsPlanner {
  constructor(
    private readonly page: Page,
    private readonly request: APIRequestContext,
  ) {}

  async open(address = ''): Promise<void> {
    await this.page.goto(`/trips/${address}`);
    await expect(this.page.getByTestId('trips-page')).toBeVisible();
  }

  dayFromNow(days: number): string {
    const date = new Date();
    const shown = new Date(date.getFullYear(), date.getMonth(), date.getDate() + days);
    const month = String(shown.getMonth() + 1).padStart(2, '0');
    const day = String(shown.getDate()).padStart(2, '0');
    return `${shown.getFullYear()}-${month}-${day}`;
  }

  async pickDay(field: string, day: string): Promise<void> {
    const [year, month, dayOfMonth] = day.split('-').map(Number);
    await this.page.getByTestId(field).click();
    await this.page.getByTestId('date-month-year').click();
    await this.page.getByTestId('date-year').selectOption(String(year));
    await this.page.getByTestId(`date-month-${month}`).click();
    await this.page
      .locator('.cal-day')
      .filter({ hasText: new RegExp(`^\\s*${dayOfMonth}\\s*$`) })
      .click();
  }

  /** Stores a trip of three days starting in a month, without the screens. */
  async planTrip(place: string): Promise<PlannedTrip> {
    const id = crypto.randomUUID();
    const days = [30, 31, 32].map((offset) => this.dayFromNow(offset));
    const response = await this.request.put(`${API}/trips/${id}`, {
      data: { place, startsOn: days[0], endsOn: days[2] },
    });
    expect(response.status()).toBe(201);
    return { id, days };
  }

  async addPlace(
    trip: PlannedTrip,
    place: { name: string; day?: string; time?: string; sortKey: number },
  ) {
    const response = await this.request.put(`${API}/places/${crypto.randomUUID()}`, {
      data: { tripId: trip.id, ...place },
    });
    expect(response.status()).toBe(201);
  }

  place(name: string): Locator {
    return this.page.getByTestId('place').filter({ hasText: name });
  }

  dialog(): Locator {
    return this.page.getByRole('dialog');
  }

  async save(): Promise<void> {
    await this.dialog().getByTestId('save').click();
    await expect(this.dialog()).toHaveCount(0);
  }
}
