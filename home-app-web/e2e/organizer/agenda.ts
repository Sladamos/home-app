import { Locator, Page, expect } from '@playwright/test';

const MONTHS_TO_TRY = 24;

export class Agenda {
  constructor(private readonly page: Page) {}

  async open(address = ''): Promise<void> {
    await this.page.goto(`/organizer/${address}`);
    await expect(this.page.getByTestId('organizer-page')).toBeVisible();
  }

  dayAfter(days: number): string {
    const date = new Date();
    return this.textOf(new Date(date.getFullYear(), date.getMonth(), date.getDate() + days));
  }

  monthsAfter(day: string, months: number): string {
    const [year, month, dayOfMonth] = day.split('-').map(Number);
    const lastDay = new Date(year, month + months, 0).getDate();
    return this.textOf(new Date(year, month - 1 + months, Math.min(dayOfMonth, lastDay)));
  }

  async add(sentence: string): Promise<void> {
    await this.page.getByTestId('quick-text').fill(sentence);
    await this.page.getByTestId('quick-save').click();
    await expect(this.page.getByTestId('quick-text')).toHaveValue('');
  }

  async addOn(title: string, day: string): Promise<void> {
    await this.add(`${title} ${day}`);
  }

  async showDay(day: string): Promise<Locator> {
    const shown = this.page.getByTestId(`day-${day}`);
    const first = this.page.locator('[data-testid^="day-"]').first();
    for (let tried = 0; tried < MONTHS_TO_TRY && !(await shown.count()); tried++) {
      const start = (await first.getAttribute('data-testid')) ?? '';
      const direction = `day-${day}` < start ? 'month-previous' : 'month-next';
      await this.page.getByTestId(direction).click();
      await expect(first).not.toHaveAttribute('data-testid', start);
    }
    await expect(shown).toBeVisible();
    return shown;
  }

  task(title: string): Locator {
    return this.page.getByTestId('task-chip').filter({ hasText: title });
  }

  async taskOn(title: string, day: string): Promise<Locator> {
    const cell = await this.showDay(day);
    return cell.getByTestId('task-chip').filter({ hasText: title });
  }

  async doneOn(title: string, day: string): Promise<Locator> {
    const cell = await this.showDay(day);
    return cell.getByTestId('done-chip').filter({ hasText: title });
  }

  undated(title: string): Locator {
    return this.page.getByTestId('undated').getByTestId('task-chip').filter({ hasText: title });
  }

  async typeInto(field: string, text: string): Promise<void> {
    await this.page.getByTestId(field).click();
    await expect(this.page.getByTestId(field)).toBeFocused();
    await expect(this.page.getByTestId(field)).toHaveJSProperty('tagName', 'INPUT');
    await this.page.keyboard.type(text);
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

  async openWarranty(name: string): Promise<Locator> {
    await this.warranty(name).click();
    const details = this.page.getByTestId('warranty-details');
    await expect(details).toBeVisible();
    return details;
  }

  async addWarranty(name: string, validUntil: string): Promise<void> {
    await this.page.getByTestId('new-warranty').click();
    await this.page.getByTestId('name').fill(name);
    await this.page.getByTestId('period-DATE').click();
    await this.pickDay('valid-until', validUntil);
    await this.page.getByTestId('save').click();
    await this.noDialog();
  }

  warranty(name: string): Locator {
    return this.page.getByTestId('warranty').filter({ hasText: name });
  }

  equipment(name: string): Locator {
    return this.page.getByTestId('equipment').filter({ hasText: name });
  }

  async addEquipment(name: string): Promise<Locator> {
    await this.page.getByTestId('new-equipment').click();
    await this.page.getByTestId('name').fill(name);
    await this.page.getByTestId('save').click();
    return this.equipmentCard();
  }

  async openEquipment(name: string): Promise<Locator> {
    await this.equipment(name).click();
    return this.equipmentCard();
  }

  note(text: string): Locator {
    return this.page.getByTestId('note').filter({ hasText: text });
  }

  async addNote(text: string): Promise<void> {
    await this.page.getByTestId('new-note').click();
    await this.page.getByTestId('note-text').fill(text);
    await this.page.getByTestId('save').click();
    await expect(this.note(text)).toBeVisible();
  }

  checklist(name: string): Locator {
    return this.page.getByTestId('checklist').filter({ hasText: name });
  }

  async addChecklist(name: string, ...items: readonly string[]): Promise<void> {
    await this.page.getByTestId('new-checklist').click();
    await this.page.getByTestId('name').fill(name);
    await this.page.getByTestId('save').click();
    await expect(this.page.getByTestId('checklist-form')).toHaveCount(0);
    await this.addItems(name, ...items);
  }

  async addItems(name: string, ...items: readonly string[]): Promise<void> {
    const list = this.checklist(name);
    for (const item of items) {
      await list.getByTestId('add-item').fill(item);
      await list.getByTestId('add-item').press('Enter');
      await expect(list.getByTestId('waiting-item').filter({ hasText: item })).toBeVisible();
    }
  }

  async noDialog(): Promise<void> {
    await expect(this.page.getByRole('dialog')).toHaveCount(0);
  }

  private async equipmentCard(): Promise<Locator> {
    const card = this.page.getByTestId('equipment-details');
    await expect(card).toBeVisible();
    return card;
  }

  private textOf(date: Date): string {
    const month = String(date.getMonth() + 1).padStart(2, '0');
    return `${date.getFullYear()}-${month}-${String(date.getDate()).padStart(2, '0')}`;
  }
}
