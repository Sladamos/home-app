import { Locator, Page, expect } from '@playwright/test';

export class Notebook {
  constructor(private readonly page: Page) {}

  async open(address = ''): Promise<void> {
    await this.page.goto(`/organizer/notes${address}`);
    await expect(this.page.getByTestId('note-tree')).toBeVisible();
  }

  async add(title: string): Promise<void> {
    await this.page.getByTestId('new-page').click();
    await this.name(title);
  }

  async addUnder(parent: string, title: string): Promise<void> {
    await this.leaf(parent).hover();
    await this.leaf(parent).getByTestId('add-subpage').click();
    await this.name(title);
  }

  async name(title: string): Promise<void> {
    await expect(this.title).toHaveValue('');
    await expect(this.title).toBeFocused();
    await this.title.fill(title);
    await this.saved();
    await expect(this.leaf(title)).toBeVisible();
  }

  async write(text: string): Promise<void> {
    await this.text.click();
    await this.page.keyboard.press('Control+End');
    await this.page.keyboard.type(text);
  }

  async choose(block: string): Promise<void> {
    await this.page.keyboard.type('/');
    await this.page.getByTestId(`block-${block}`).click();
  }

  async saved(): Promise<void> {
    await expect(this.state).toHaveText('Zapisano');
  }

  async openPage(title: string): Promise<void> {
    await this.leaf(title).getByTestId('open-page').click();
    await expect(this.title).toHaveValue(title);
  }

  async more(action: string): Promise<void> {
    await this.page.getByTestId('page-more').click();
    await this.page.getByTestId(`page-${action}`).click();
  }

  leaf(title: string): Locator {
    return this.page.getByTestId('tree-page').filter({ hasText: title });
  }

  get leaves(): Locator {
    return this.page.getByTestId('tree-page');
  }

  get title(): Locator {
    return this.page.getByTestId('page-title');
  }

  get text(): Locator {
    return this.page.getByTestId('note-content').getByRole('textbox', { name: 'Treść' });
  }

  get state(): Locator {
    return this.page.getByTestId('page-state');
  }
}
