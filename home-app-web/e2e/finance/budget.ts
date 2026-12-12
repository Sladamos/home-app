import { Locator, Page, expect } from '@playwright/test';

export class Budget {
  constructor(private readonly page: Page) {}

  async open(address = ''): Promise<void> {
    await this.page.goto(`/finance/${address}`);
    await expect(this.page.getByTestId('finance-page')).toBeVisible();
  }

  async addAccount(name: string, type: string): Promise<void> {
    await this.page.getByTestId('add-account').click();
    await this.page.getByTestId('name').fill(name);
    await this.page.getByTestId(`account-type-${type}`).click();
    await this.save();
  }

  async addIncome(title: string, amount: string, to: string): Promise<void> {
    await this.start('INCOME', amount);
    await this.page.getByTestId('title').fill(title);
    await this.page.getByTestId('to').selectOption({ label: to });
    await this.save();
  }

  async addTransfer(amount: string, from: string, to: string): Promise<void> {
    await this.start('TRANSFER', amount);
    await this.page.getByTestId('from').selectOption({ label: from });
    await this.page.getByTestId('to').selectOption({ label: to });
    await this.save();
  }

  async startExpense(title: string, amount: string, from: string): Promise<void> {
    await this.start('EXPENSE', amount);
    await this.chooseKind('Jedzenie');
    await this.page.getByTestId('title').fill(title);
    await this.page.getByTestId('from').selectOption({ label: from });
  }

  async startPurchase(title: string, from: string): Promise<void> {
    await this.page.getByTestId('add-operation').click();
    await this.press('mode-several');
    await this.page.getByTestId('title').fill(title);
    await this.page.getByTestId('from').selectOption({ label: from });
  }

  async chooseKind(name: string): Promise<void> {
    await this.page.getByTestId('kind-select').selectOption({ label: name });
  }

  async lend(person: string, amount: string, from: string): Promise<void> {
    await this.page.getByTestId('add-debt').click();
    await this.page.getByTestId('person').fill(person);
    await this.page.getByTestId('amount').fill(amount);
    await this.page.getByTestId('from').selectOption({ label: from });
    await this.save();
  }

  async borrow(person: string, amount: string, to: string): Promise<void> {
    await this.page.getByTestId('add-debt').click();
    await this.press('loan-BORROWED');
    await this.page.getByTestId('person').fill(person);
    await this.page.getByTestId('amount').fill(amount);
    await this.page.getByTestId('to').selectOption({ label: to });
    await this.save();
  }

  debt(person: string): Locator {
    return this.page.getByTestId('debt').filter({ hasText: person });
  }

  async fillPart(index: number, kind: string, amount: string): Promise<void> {
    const part = this.page.getByTestId('part').nth(index);
    await part.getByTestId('part-kind').selectOption({ label: kind });
    await part.getByTestId('part-amount').fill(amount);
  }

  async save(): Promise<void> {
    await this.page.getByTestId('save').click();
    await expect(this.page.getByRole('dialog')).toHaveCount(0);
  }

  operation(title: string): Locator {
    return this.page.getByTestId('operation').filter({ hasText: title });
  }

  tile(name: string): Locator {
    return this.page.locator('[data-testid^="account-"]').filter({ hasText: name });
  }

  async drag(moved: string, target: string): Promise<void> {
    const start = await this.middleOf(moved);
    const end = await this.middleOf(target);
    await this.page.mouse.move(start.x, start.y);
    await this.page.mouse.down();
    await this.page.mouse.move(end.x, end.y, { steps: 15 });
    await this.page.mouse.up();
  }

  private async middleOf(name: string): Promise<{ x: number; y: number }> {
    const box = await this.tile(name).boundingBox();
    if (!box) {
      throw new Error(`The tile ${name} is not visible`);
    }
    return { x: box.x + box.width / 2, y: box.y + box.height / 2 };
  }

  async press(testId: string): Promise<void> {
    const button = this.page.getByTestId(testId);
    await button.click();
    await expect(button).toHaveAttribute('aria-pressed', 'true');
  }

  private async start(type: string, amount: string): Promise<void> {
    await this.page.getByTestId('add-operation').click();
    await this.press(`type-${type}`);
    await this.page.getByTestId('amount').fill(amount);
  }
}
