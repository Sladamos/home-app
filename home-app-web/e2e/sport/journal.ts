import { Locator, Page, expect } from '@playwright/test';

export class SportJournal {
  constructor(private readonly page: Page) {}

  async open(address = ''): Promise<void> {
    await this.page.goto(`/sport/${address}`);
    await expect(this.page.getByTestId('sport-page')).toBeVisible();
  }

  dayAgo(days: number): string {
    const date = new Date();
    const shown = new Date(date.getFullYear(), date.getMonth(), date.getDate() - days);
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

  async addSwim(distance: string, time: string): Promise<void> {
    await this.page.getByTestId('add-swim').click();
    await this.page.getByTestId('swim-distance').fill(distance);
    await this.page.getByTestId('swim-time').fill(time);
    await this.page.getByTestId('save').click();
    await this.noDialog();
  }

  async addWeight(kilograms: string, daysAgo = 0): Promise<void> {
    await this.page.getByTestId('add-weight').click();
    if (daysAgo) {
      await this.pickDay('weight-day', this.dayAgo(daysAgo));
    }
    await this.page.getByTestId('weight-kilograms').fill(kilograms);
    await this.page.getByTestId('save').click();
    await this.noDialog();
  }

  async addBloodPressure(systolic: string, diastolic: string, time: string): Promise<void> {
    await this.page.getByTestId('add-blood-pressure').click();
    await this.page.getByTestId('pressure-time').fill(time);
    await this.page.getByTestId('pressure-systolic').fill(systolic);
    await this.page.getByTestId('pressure-diastolic').fill(diastolic);
    await this.page.getByTestId('save').click();
    await this.noDialog();
  }

  async drawTrail(clicks: readonly (readonly [number, number])[]): Promise<void> {
    const map = this.page.getByTestId('trail-editor-map');
    await expect(map.locator('.leaflet-tile-loaded').first()).toBeVisible();
    for (const [x, y] of clicks) {
      await map.click({ position: { x, y } });
      await expect(this.page.getByText('Wyznaczam trasę…')).toHaveCount(0);
    }
  }

  row(
    kind: 'swim' | 'weight' | 'pressure' | 'workout' | 'exercise' | 'trip',
    text: string,
  ): Locator {
    return this.page.getByTestId(`${kind}-row`).filter({ hasText: text });
  }

  async noDialog(): Promise<void> {
    await expect(this.page.getByRole('dialog')).toHaveCount(0);
  }
}
