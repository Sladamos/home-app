import assert from 'node:assert/strict';
import { test } from 'node:test';
import { fileURLToPath } from 'node:url';
import { ESLint } from 'eslint';

const web = fileURLToPath(new URL('..', import.meta.url));
const eslint = new ESLint({ cwd: web });

async function bordersBrokenBy(file, code) {
  const [result] = await eslint.lintText(code, { filePath: `${web}${file}` });
  return result.messages.filter((message) => message.ruleId === 'no-restricted-imports');
}

test('a module may not use files of another module', async () => {
  const broken = await bordersBrokenBy(
    'projects/organizer/src/app/organizer/border.ts',
    "import { FinancePage } from '../../../../finance/src/app/finance/finance-page';\nexport const page = FinancePage;\n",
  );
  assert.equal(broken.length, 1);
});

test('a module may not use the files behind the shell', async () => {
  const broken = await bordersBrokenBy(
    'projects/books/src/app/books/border.ts',
    "import { DateField } from '../../../../shell/src/lib/date-field';\nexport const field = DateField;\n",
  );
  assert.equal(broken.length, 1);
});

test('the shell may not use a module', async () => {
  const broken = await bordersBrokenBy(
    'projects/shell/src/lib/border.ts',
    "import { BooksPage } from '../../../books/src/app/books/books-page';\nexport const page = BooksPage;\n",
  );
  assert.equal(broken.length, 1);
});

test('a module may use the shell and its own files', async () => {
  const broken = await bordersBrokenBy(
    'projects/finance/src/app/finance/border.ts',
    "import { DateField } from '@home-app/shell';\nimport { Money } from './money';\nexport const used = [DateField, Money];\n",
  );
  assert.deepEqual(broken, []);
});
