import { randomUUID } from 'node:crypto';
import AxeBuilder from '@axe-core/playwright';
import { photo } from './proof-files';
import { expect, test } from './test';

const STANDARD = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa'];
const CONTENT = '**/api/organizer/note-pages/*/content';

test.beforeEach(async ({ notebook }) => {
  await notebook.open();
});

test('a note saves itself while it is written', async ({ page, notebook }) => {
  await expect(page.getByTestId('no-pages')).toBeVisible();
  await notebook.add('Kafka');
  await page.keyboard.press('Enter');
  await page.keyboard.type('# Konsument');
  await page.keyboard.press('Enter');
  await page.keyboard.type('- kolejność tylko w partycji');
  await expect(notebook.state).toHaveText('Zapisuję…');
  await notebook.saved();

  await page.reload();

  await expect(notebook.title).toHaveValue('Kafka');
  await expect(notebook.text.getByRole('heading', { name: 'Konsument' })).toBeVisible();
  await expect(notebook.text.getByRole('listitem')).toHaveText('kolejność tylko w partycji');
  await expect(page.getByTestId('open-notePages')).toContainText('1');
});

test('leaving right after writing loses nothing', async ({ page, notebook }) => {
  await notebook.add('Pierwsza');
  await notebook.add('Druga');
  await notebook.write('Ostatnie słowo');
  await notebook.openPage('Pierwsza');
  await notebook.openPage('Druga');
  await expect(notebook.text).toContainText('Ostatnie słowo');

  await notebook.write(' i jeszcze');
  await page.getByTestId('open-tasks').click();
  await expect(page.getByTestId('search')).toHaveAttribute('placeholder', 'Szukaj zadań');
  await page.goBack();
  await expect(notebook.text).toContainText('Ostatnie słowo i jeszcze');
});

test('a note that cannot be saved is not lost without a question', async ({ page, notebook }) => {
  await notebook.add('Pierwsza');
  await notebook.add('Druga');
  await page.route(CONTENT, (route) =>
    route.request().method() === 'PUT' ? route.abort() : route.fallback(),
  );
  await notebook.write('Ważne');
  await expect(notebook.state).toHaveText('Nie zapisano, próbuję ponownie');

  const question = page.getByRole('alertdialog');
  await notebook.leaf('Pierwsza').getByTestId('open-page').click();
  await question.getByRole('button', { name: 'Zostań' }).click();
  await page.getByTestId('open-tasks').click();
  await question.getByRole('button', { name: 'Zostań' }).click();
  await notebook.more('remove');
  await question.getByRole('button', { name: 'Zostań' }).click();
  await expect(notebook.text).toContainText('Ważne');

  await page.unroute(CONTENT);
  await notebook.saved();
  await page.reload();
  await expect(notebook.text).toContainText('Ważne');
});

test('changes from another computer are neither overwritten nor hidden', async ({
  page,
  notebook,
  request,
}) => {
  await notebook.add('Wspólna');
  const [{ id }] = await (await request.get('/api/organizer/note-pages')).json();
  const writeElsewhere = async (text: string, revision: number) => {
    const paragraph = { type: 'paragraph', content: [{ type: 'text', text }] };
    const document = JSON.stringify({ type: 'doc', content: [paragraph] });
    const data = { title: 'Wspólna', document, revision };
    const written = await request.put(`/api/organizer/note-pages/${id}/content`, { data });
    expect(written.ok()).toBe(true);
  };
  await writeElsewhere('Z drugiego komputera', 1);
  await notebook.write('Stąd');

  const question = page.getByRole('alertdialog');
  await expect(question).toContainText('zmieniono w innym miejscu');
  await question.getByRole('button', { name: 'Zostaw moją' }).click();
  await notebook.saved();
  await expect(notebook.text).toContainText('Stąd');

  await writeElsewhere('Jeszcze raz stamtąd', 3);
  await page.evaluate(() => window.dispatchEvent(new Event('focus')));
  await expect(notebook.text).toHaveText('Jeszcze raz stamtąd');
});

test('every kind of block is chosen from the menu and stays after reading again', async ({
  page,
  notebook,
}) => {
  await notebook.add('Bloki');
  await page.keyboard.press('Enter');
  await page.keyboard.type('/nagłówek');
  await expect(page.getByTestId('block-menu').getByRole('option')).toHaveCount(3);
  await page.keyboard.press('ArrowDown');
  await page.keyboard.press('Enter');
  await page.keyboard.type('Drugi poziom');
  await page.keyboard.press('Enter');
  await notebook.choose('toDo');
  await page.keyboard.type('mleko');
  await page.keyboard.press('Enter');
  await page.keyboard.press('Enter');
  await notebook.choose('quote');
  await page.keyboard.type('cytat');
  await page.keyboard.press('Enter');
  await page.keyboard.press('Enter');
  await notebook.choose('line');
  await notebook.choose('code');
  await page.keyboard.type('SELECT 1;');
  await page.getByTestId('code-language').selectOption('sql');
  await notebook.write('');
  await notebook.choose('table');
  await page.keyboard.type('Metraż');
  await page.getByTestId('addRowAfter').click();
  await page.getByTestId('deleteColumn').click();
  await notebook.text.getByRole('checkbox').check();
  await notebook.saved();

  await page.reload();

  const { text } = notebook;
  await expect(text.getByRole('heading', { level: 2 })).toHaveText('Drugi poziom');
  await expect(text.getByRole('checkbox')).toBeChecked();
  await expect(text.locator('blockquote')).toHaveText('cytat');
  await expect(text.locator('hr')).toHaveCount(1);
  await expect(text.locator('pre')).toHaveText('SELECT 1;');
  await expect(page.getByTestId('code-language')).toHaveValue('sql');
  await expect(text.getByRole('row')).toHaveCount(4);
  await expect(text.getByRole('columnheader')).toHaveCount(2);
});

test('the block menu goes away and a slash stays a slash', async ({ page, notebook }) => {
  await notebook.add('Ukośnik');
  await page.keyboard.press('Enter');
  await page.keyboard.type('/');
  await expect(page.getByTestId('block-menu')).toBeVisible();
  await page.keyboard.press('Escape');
  await expect(page.getByTestId('block-menu')).toHaveCount(0);
  await page.keyboard.type('tmp');
  await expect(page.getByTestId('block-menu')).toHaveCount(0);
  await expect(notebook.text).toContainText('/tmp');
});

test('a block is chosen even when Enter comes before the menu is drawn', async ({
  page,
  notebook,
}) => {
  await notebook.add('Szybko');
  await page.keyboard.press('Enter');
  await expect(notebook.text).toBeFocused();
  await notebook.text.evaluate(async (text) => {
    document.execCommand('insertText', false, '/kod');
    await Promise.resolve();
    text.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter', bubbles: true }));
  });
  await expect(page.getByTestId('code-language')).toBeVisible();
  await expect(notebook.text).not.toContainText('/kod');
});

test('a formula is shown while it is written', async ({ page, notebook }) => {
  await notebook.add('Wzory');
  await page.keyboard.press('Enter');
  await notebook.choose('formula');
  const formula = page.getByTestId('formula');
  await page.getByTestId('formula-text').fill('\\frac{a}{b}');
  await expect(formula.locator('.mfrac')).toBeVisible();
  await page.getByTestId('formula-text').press('Enter');
  await expect(page.getByTestId('formula-text')).toHaveCount(0);
  await page.keyboard.type('Pole to $x^2$ i tyle');
  await expect(formula).toHaveCount(2);
  await notebook.saved();

  await page.reload();
  await expect(formula).toHaveCount(2);
  await formula.first().click();
  await expect(page.getByTestId('formula-text')).toHaveValue('\\frac{a}{b}');
  await page.getByTestId('formula-text').fill('');
  await page.getByTestId('formula-text').press('Escape');
  await expect(formula).toHaveCount(1);
});

test('a picture is added, narrowed, enlarged and kept', async ({ page, notebook }) => {
  await notebook.add('Plan');
  await page.getByTestId('picture-file').setInputFiles(photo('plan.png', 300, 200));
  const picture = page.getByTestId('note-picture');
  await expect(picture).toBeVisible();
  const whole = (await picture.boundingBox())?.width ?? 0;
  await page.getByTestId('picture-size').focus();
  await page.keyboard.press('ArrowLeft');
  await page.keyboard.press('ArrowLeft');
  await notebook.saved();

  await page.reload();
  await expect(picture).toBeVisible();
  expect((await picture.boundingBox())?.width ?? 0).toBeLessThan(whole);
  await expect(picture.locator('img')).toHaveJSProperty('naturalWidth', 300);
  await picture.dblclick();
  await expect(page.getByTestId('picture-viewer')).toBeVisible();
  await page.keyboard.press('Escape');
  await expect(page.getByTestId('picture-viewer')).toHaveCount(0);

  await page.getByTestId('picture-file').setInputFiles({
    name: 'umowa.png',
    mimeType: 'image/png',
    buffer: Buffer.from('to nie obrazek'),
  });
  await expect(page.getByTestId('toast')).toContainText('umowa.png');
  await expect(picture).toHaveCount(1);
});

test('selected text is marked and linked', async ({ page, notebook }) => {
  await notebook.add('Tekst');
  await page.keyboard.press('Enter');
  await page.keyboard.type('ogłoszenie');
  await page.keyboard.press('Shift+Home');
  await page.getByTestId('mark-bold').click();
  await expect(page.getByTestId('mark-bold')).toHaveAttribute('aria-pressed', 'true');
  await page.getByTestId('mark-link').click();
  await page.getByTestId('link-address').fill('example.com/lipowa');
  await page.getByTestId('link-save').click();
  const link = notebook.text.getByRole('link', { name: 'ogłoszenie' });
  await expect(link).toHaveAttribute('href', 'https://example.com/lipowa');
  await expect(notebook.text.locator('strong')).toHaveText('ogłoszenie');

  await link.click();
  await page.getByTestId('link-remove').click();
  await expect(link).toHaveCount(0);
  await expect(notebook.text).toContainText('ogłoszenie');
});

test('blocks are moved, repeated and removed with the handle', async ({ page, notebook }) => {
  await notebook.add('Kolejność');
  await page.keyboard.press('Enter');
  for (const text of ['raz', 'dwa', 'trzy']) {
    await page.keyboard.type(text);
    await page.keyboard.press('Enter');
  }
  const paragraphs = notebook.text.locator('p');
  const act = async (text: string, action: string) => {
    await paragraphs.filter({ hasText: text }).first().hover();
    await page.getByTestId('block-grip').click();
    await page.getByTestId(`block-${action}`).click();
  };
  await act('trzy', 'up');
  await expect(paragraphs).toHaveText(['raz', 'trzy', 'dwa', '']);
  await act('raz', 'down');
  await expect(paragraphs).toHaveText(['trzy', 'raz', 'dwa', '']);
  await act('raz', 'copy');
  await expect(paragraphs).toHaveText(['trzy', 'raz', 'raz', 'dwa', '']);
  await act('trzy', 'remove');
  await expect(paragraphs).toHaveText(['raz', 'raz', 'dwa', '']);
});

test('subpages are folded, moved and pinned', async ({ page, notebook }) => {
  await notebook.add('Mieszkanie');
  await notebook.addUnder('Mieszkanie', 'Oględziny');
  await notebook.add('Rata');
  await notebook.leaf('Rata').dragTo(notebook.leaf('Mieszkanie'));
  await expect(page.getByTestId('toast')).toContainText('Przeniesiono: Rata');
  await notebook.openPage('Mieszkanie');
  await expect(page.getByTestId('subpage')).toHaveText(['Oględziny', 'Rata']);

  await notebook.leaf('Mieszkanie').getByTestId('fold-page').click();
  await expect(notebook.leaves).toHaveCount(1);
  await page.getByTestId('subpages').getByRole('button', { name: 'Rata', exact: true }).click();
  await expect(notebook.leaves).toHaveCount(3);

  await notebook.more('move');
  await page.getByTestId('move-to-top').click();
  await expect(page.getByTestId('path-page')).toHaveCount(0);
  await notebook.leaf('Rata').dragTo(notebook.leaf('Mieszkanie'), {
    targetPosition: { x: 60, y: 3 },
  });
  await expect(notebook.leaves).toHaveText([/Rata/, /Mieszkanie/, /Oględziny/]);

  await page.getByTestId('pin-page').click();
  await expect(page.getByTestId('pinned-page')).toHaveText(/Rata/);
  await page.reload();
  await expect(page.getByTestId('pinned-page')).toHaveText(/Rata/);
  await page.getByTestId('pin-page').click();
  await expect(page.getByTestId('pinned-page')).toHaveCount(0);
});

test('a removed note takes its subpages along and brings them back', async ({ page, notebook }) => {
  await notebook.add('Mieszkanie');
  await notebook.addUnder('Mieszkanie', 'Oględziny');
  await notebook.add('Nauka');
  await notebook.openPage('Mieszkanie');
  const question = page.getByRole('alertdialog');
  await notebook.more('remove');
  await expect(question).toContainText('„Mieszkanie” i 1 podstrona trafią do kosza.');
  await question.getByRole('button', { name: 'Usuń' }).click();
  await expect(notebook.leaves).toHaveText([/Nauka/]);
  await expect(notebook.title).toHaveValue('Nauka');
  await page.getByTestId('toast').getByRole('button').click();
  await expect(notebook.leaves).toHaveCount(3);
  await expect(notebook.title).toHaveValue('Mieszkanie');

  await notebook.more('remove');
  await question.getByRole('button', { name: 'Usuń' }).click();
  await page.getByTestId('open-trash').click();
  const trashed = page.getByTestId('trashed-page');
  await expect(trashed).toContainText('Notatka: Mieszkanie + 1 podstrona');
  await trashed.getByTestId('restore').click();
  await page.getByTestId('open-notePages').click();
  await expect(notebook.leaves).toHaveCount(3);
});

test('notes are found by words in their names and texts', async ({ page, notebook }) => {
  await notebook.add('Remont');
  await notebook.addUnder('Remont', 'Zakupy');
  await notebook.write('Płytki do łazienki');
  await notebook.saved();
  await page.getByTestId('search').fill('lazienk');
  const result = page.getByTestId('note-result');
  await expect(result).toHaveCount(1);
  await expect(result).toContainText('Remont');
  await expect(result.locator('mark:visible')).toHaveText('łazienk');
  await page.getByTestId('search').fill('rower');
  await expect(page.getByTestId('no-note-results')).toContainText('rower');
  await page.getByTestId('search').fill('zakup');
  await result.click();
  await expect(notebook.title).toHaveValue('Zakupy');
  await expect(page.getByTestId('search')).toHaveValue('');
});

test('a note from a newer version is neither shown broken nor overwritten', async ({
  page,
  notebook,
  request,
}) => {
  const id = randomUUID();
  const address = `/api/organizer/note-pages/${id}`;
  await request.put(address, { data: { title: 'Szkic' } });
  const document = JSON.stringify({ type: 'doc', content: [{ type: 'hologram' }] });
  await request.put(`${address}/content`, { data: { title: 'Szkic', document, revision: 0 } });

  await notebook.open(`?page=${id}`);

  await expect(page.getByTestId('note-unreadable')).toBeVisible();
  await expect(notebook.text).toHaveCount(0);
  const kept = await (await request.get(`${address}/content`)).json();
  expect(kept).toMatchObject({ document, revision: 1 });
});

test('notes work in a narrow window and are accessible in both themes', async ({
  page,
  notebook,
}) => {
  await notebook.add('Mieszkanie');
  await notebook.addUnder('Mieszkanie', 'Oględziny');
  await page.keyboard.press('Enter');
  await page.keyboard.type('Winda i piwnica');
  await page.keyboard.press('Enter');
  await notebook.choose('code');
  await page.keyboard.type('String name = "Ala"; // tekst');
  await page.getByTestId('code-language').selectOption('java');
  await notebook.write('/');
  await expect(page.getByTestId('block-menu')).toBeVisible();
  for (const theme of ['dark', 'light']) {
    await page.evaluate((chosen) => {
      document.documentElement.dataset['theme'] = chosen;
    }, theme);
    await page.evaluate(() =>
      Promise.allSettled(document.getAnimations().map((animation) => animation.finished)),
    );
    const { violations } = await new AxeBuilder({ page }).withTags(STANDARD).analyze();
    const problems = violations.map(({ id, nodes }) => ({
      theme,
      id,
      nodes: nodes.map((node) => node.target.join(' ')),
    }));
    expect(problems).toEqual([]);
  }
  await page.keyboard.press('Escape');

  await page.setViewportSize({ width: 600, height: 800 });
  await page.reload();
  await expect(notebook.title).toBeVisible();
  await page.getByTestId('toggle-tree').click();
  await expect(notebook.title).toBeHidden();
  await notebook.leaf('Mieszkanie').first().getByTestId('open-page').click();
  await expect(notebook.title).toHaveValue('Mieszkanie');
  await expect(notebook.title).toBeVisible();
});

test('a page is removed from the tree and from the subpages without leaving the open one', async ({
  page,
  notebook,
}) => {
  await notebook.add('Mieszkanie');
  await notebook.addUnder('Mieszkanie', 'Oględziny');
  await notebook.addUnder('Mieszkanie', 'Raty');
  await notebook.openPage('Mieszkanie');
  const question = page.getByRole('alertdialog');
  const subpages = page.getByTestId('subpages').getByTestId('subpage');

  await notebook.leaf('Oględziny').hover();
  await notebook.leaf('Oględziny').getByTestId('remove-page').click();
  await question.getByRole('button', { name: 'Anuluj' }).click();
  await expect(subpages).toHaveCount(2);

  await notebook.leaf('Oględziny').hover();
  await notebook.leaf('Oględziny').getByTestId('remove-page').click();
  await question.getByRole('button', { name: 'Usuń' }).click();
  await expect(subpages).toHaveText([/Raty/]);
  await expect(notebook.title).toHaveValue('Mieszkanie');
  await page.getByTestId('toast').getByRole('button').click();
  await expect(subpages).toHaveCount(2);

  await subpages.filter({ hasText: 'Raty' }).getByTestId('remove-page').click();
  await question.getByRole('button', { name: 'Usuń' }).click();
  await expect(subpages).toHaveText([/Oględziny/]);
  await expect(notebook.title).toHaveValue('Mieszkanie');
});

test('the note tells what can be added and how', async ({ page, notebook }) => {
  await notebook.add('Nauka');
  await page.getByTestId('note-guide-open').click();

  const guide = page.getByTestId('note-guide');
  await expect(guide).toContainText('Co można dodać');
  await expect(guide.getByText('/tabela', { exact: true })).toBeInViewport();
  await expect(guide).toContainText('/obrazek');
  await page.keyboard.press('Escape');
  await expect(guide).toHaveCount(0);

  await notebook.write('/tabela');
  await page.keyboard.press('Enter');
  await expect(notebook.text.locator('table')).toBeVisible();
});

test('a drawing is made with every tool, kept and changed later', async ({ page, notebook }) => {
  await notebook.add('Nauka');
  await notebook.write('');
  await notebook.choose('drawing');
  const drawing = page.getByTestId('note-drawing');
  const strokes = drawing.locator('path.stroke');
  await expect(page.getByTestId('draw-PEN')).toHaveAttribute('aria-pressed', 'true');

  await notebook.draw([60, 60], [120, 90], [180, 60]);
  await page.getByTestId('draw-RED').click();
  await page.getByTestId('draw-LINE').click();
  await notebook.draw([60, 150], [260, 154]);
  await page.getByTestId('draw-CIRCLE').click();
  await notebook.draw([350, 100], [390, 100]);
  await expect(strokes).toHaveCount(3);
  await page.keyboard.press('Control+z');
  await expect(strokes).toHaveCount(2);
  await page.keyboard.press('Control+y');
  await expect(strokes).toHaveCount(3);
  await page.getByTestId('draw-done').click();
  await expect(page.getByTestId('draw-tools')).toHaveCount(0);
  await notebook.saved();

  await page.reload();
  await expect(strokes).toHaveCount(3);
  await drawing.getByRole('button', { name: 'Edytuj rysunek' }).click();
  await page.getByTestId('draw-ERASER').click();
  await notebook.draw([150, 150], [150, 151]);
  await expect(strokes).toHaveCount(2);
  await page.keyboard.press('Escape');
  await notebook.saved();
  await page.reload();
  await expect(strokes).toHaveCount(2);
});

test('an empty drawing disappears and a drawing never loses its lowest part', async ({
  page,
  notebook,
}) => {
  await notebook.add('Nauka');
  await notebook.write('');
  await notebook.choose('drawing');
  const drawing = page.getByTestId('note-drawing');
  await expect(drawing).toBeVisible();
  await page.keyboard.press('Escape');
  await expect(drawing).toHaveCount(0);
  await page.keyboard.type('Dalej');
  await expect(notebook.text).toContainText('Dalej');

  await notebook.write(' ');
  await page.keyboard.press('Enter');
  await notebook.choose('drawing');
  await notebook.draw([60, 60], [70, 230]);
  const size = page.getByTestId('draw-size');
  for (let step = 0; step < 8; step++) {
    await size.press('ArrowUp');
  }
  await page.getByTestId('draw-done').click();
  const height = async () => {
    const box = await page.getByTestId('draw-area').locator('svg').getAttribute('viewBox');
    return Number(box?.split(' ').at(-1));
  };
  expect(await height()).toBeGreaterThan(160);
  expect(await height()).toBeLessThan(360);
});

test('a drawing that cannot be read is told about and left alone', async ({ page, notebook }) => {
  await notebook.add('Nauka');
  await notebook.write('');
  await notebook.choose('drawing');
  await notebook.draw([60, 60], [120, 90]);
  await page.getByTestId('draw-done').click();
  await notebook.saved();

  await page.route('**/api/organizer/note-drawings/*', (route) => route.abort());
  await page.reload();
  await expect(page.getByTestId('drawing-failed')).toContainText('Nie udało się wczytać rysunku');
  await page.unroute('**/api/organizer/note-drawings/*');
  await page.getByTestId('drawing-retry').click();
  await expect(page.getByTestId('note-drawing').locator('path.stroke')).toHaveCount(1);
});

test('a note with its subpages is printed in light, each on a new sheet', async ({
  page,
  notebook,
}) => {
  await page.addInitScript(() => {
    localStorage.setItem('home-app.theme', 'dark');
    window.print = () => document.body.setAttribute('data-printed', document.title);
  });
  await notebook.add('Nauka');
  await notebook.write('Wstęp ');
  await page.keyboard.press('Enter');
  await notebook.choose('drawing');
  await notebook.draw([60, 60], [120, 90]);
  await page.getByTestId('draw-done').click();
  await notebook.write('$$');
  await page.keyboard.type(' ');
  await page.getByTestId('formula-text').fill('x^2');
  await page.getByTestId('formula-text').press('Enter');
  await notebook.saved();
  await notebook.addUnder('Nauka', 'Algebra');
  await notebook.write('Macierze');
  await notebook.saved();
  await notebook.openPage('Nauka');

  await notebook.more('export');
  await page.getByTestId('export-FAMILY').click();

  await expect(page.locator('body')).toHaveAttribute('data-printed', 'Nauka');
  await expect(page.locator('html')).toHaveAttribute('data-theme', 'light');
  const sheets = page.locator('.paper article');
  await expect(sheets).toHaveCount(2);
  await expect(sheets.first()).toContainText('Wstęp');
  await expect(sheets.first().locator('path.stroke')).toHaveCount(1);
  await expect(sheets.first().locator('.katex')).not.toHaveCount(0);
  await expect(sheets.last()).toContainText('Macierze');
  await page.emulateMedia({ media: 'print' });
  await expect(sheets.first()).toBeVisible();
  await expect(notebook.title).toBeHidden();
  await page.emulateMedia({ media: 'screen' });

  await page.evaluate(() => window.dispatchEvent(new Event('afterprint')));
  await expect(page.locator('.paper')).toHaveCount(0);
  await expect(page.locator('html')).toHaveAttribute('data-theme', 'dark');
  await expect(page).not.toHaveTitle('Nauka');
  await expect(notebook.text).toContainText('Wstęp');
});
