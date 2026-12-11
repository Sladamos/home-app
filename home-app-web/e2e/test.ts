import { expect, test as base } from '@playwright/test';

export const test = base.extend<{ everyTextTranslated: void }>({
  everyTextTranslated: [
    async ({ page }, use) => {
      const missing: string[] = [];
      page.on('console', (message) => {
        if (message.text().includes('Missing translation')) {
          missing.push(message.text());
        }
      });
      await use();
      expect(missing, 'texts without a translation').toEqual([]);
    },
    { auto: true },
  ],
});
