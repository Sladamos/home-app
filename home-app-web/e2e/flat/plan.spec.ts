import { photo } from '../photo';
import { expect, test } from './test';

test.beforeEach(async ({ page, flats }) => {
  const id = await flats.keep('Kwiatowa 12');
  await flats.open(`plan/${id}`);
  await expect(page.getByTestId('plan-start')).toBeVisible();
});

test('a ready layout is furnished, undone and kept', async ({ page, flats }) => {
  await page.getByTestId('layout-twoRooms').click();
  const items = page.getByTestId('plan-item');
  await expect(items).not.toHaveCount(0);
  const before = await items.count();
  await page.getByTestId('find-furniture').fill('fotel');
  await page.getByTestId('add-furniture').click();
  await expect(items).toHaveCount(before + 1);
  await page.getByTestId('undo').click();
  await expect(items).toHaveCount(before);
  await page.getByTestId('redo').click();
  await expect(items).toHaveCount(before + 1);
  await flats.planSaved();

  await page.reload();
  await expect(items).toHaveCount(before + 1);
});

test('furniture is dragged, turned, copied and removed', async ({ page, flats }) => {
  await page.getByTestId('layout-studio').click();
  await page.getByTestId('find-furniture').fill('pianino');
  await page.getByTestId('add-furniture').dragTo(page.getByTestId('plan-board'));
  const piano = flats.item('Pianino');
  await expect(piano).toHaveCount(1);
  await expect(page.getByTestId('item-name')).toHaveValue('Pianino');

  const placed = await piano.getAttribute('transform');
  await page.keyboard.press('r');
  await expect(piano).not.toHaveAttribute('transform', placed ?? '');
  await page.keyboard.press('Control+z');
  await expect(piano).toHaveAttribute('transform', placed ?? '');

  await page.getByTestId('copy-item').click();
  await expect(piano).toHaveCount(2);
  await page.getByTestId('plan-board').focus();
  await page.keyboard.press('Delete');
  await expect(piano).toHaveCount(1);
  await flats.planSaved();
});

test('own furniture joins the catalogue and the plan', async ({ page, flats }) => {
  await page.getByTestId('layout-studio').click();
  await page.getByTestId('add-own-furniture').click();
  await page.getByTestId('own-name').fill('Kufer babci');
  await page.getByTestId('own-width').fill('90');
  await page.getByTestId('own-save').click();
  await expect(flats.item('Kufer babci')).toHaveCount(1);
  await expect(page.getByTestId('item-width')).toHaveValue('90');

  await page.getByTestId('forget-furniture').click();
  await expect(page.getByTestId('forget-furniture')).toHaveCount(0);
  await page.getByTestId('toast').getByRole('button', { name: 'Cofnij' }).click();
  await expect(page.getByTestId('forget-furniture')).toHaveCount(1);
  await expect(flats.item('Kufer babci')).toHaveCount(1);
});

test('rooms from sizes get a door and a new width', async ({ page, flats }) => {
  await page.getByTestId('remove-row').last().click();
  await page.getByTestId('row-width').first().fill('500');
  await page.getByTestId('arrange').click();
  await expect(page.getByTestId('plan-room')).toHaveCount(4);

  await page.getByTestId('room-row').first().click();
  await expect(page.getByTestId('room-width')).toHaveValue('500');
  await page.getByTestId('room-width').fill('450');
  await page.keyboard.press('Tab');
  await expect(page.getByTestId('plan-room').first()).toHaveAttribute('width', '450');

  await page.getByTestId('tool-DOOR').click();
  const room = await page.getByTestId('plan-room').first().boundingBox();
  if (!room) {
    throw new Error('The first room is not on the plan');
  }
  await page.mouse.click(room.x + room.width / 2, room.y + 1);
  await expect(page.getByTestId('plan-opening')).toHaveCount(1);
  await expect(page.getByTestId('opening-details')).toBeVisible();
  await flats.planSaved();
});

test('rooms are drawn over a picture in its true size', async ({ page, flats }) => {
  await page.getByTestId('plan-picture-file').setInputFiles(photo('rzut.png', 900, 600));
  const board = await page.getByTestId('plan-board').boundingBox();
  if (!board) {
    throw new Error('The plan is not shown');
  }
  const middle = { x: board.x + board.width / 2, y: board.y + board.height / 2 };
  const drag = async (across: number, down: number) => {
    await page.mouse.move(middle.x - across, middle.y - down);
    await page.mouse.down();
    await page.mouse.move(middle.x, middle.y);
    await page.mouse.move(middle.x + across, middle.y + down);
    await page.mouse.up();
  };
  await drag(100, 0);
  await page.getByTestId('wall-length').fill('400');
  await page.getByTestId('wall-length-save').click();
  await drag(100, 80);

  await expect(page.getByTestId('plan-room')).toHaveCount(1);
  await flats.planSaved();
});

test('the plan is seen in 3D and walked through', async ({ page }) => {
  await page.getByTestId('layout-threeRooms').click();
  await page.getByTestId('view-SCENE').click();
  const scene = page.getByTestId('scene');
  await expect(scene).toBeVisible();
  await page.getByTestId('walls-full').click();
  await expect(page.getByTestId('walls-full')).toHaveAttribute('aria-pressed', 'true');

  await page.getByTestId('view-WALK').click();
  const start = await scene.getAttribute('data-place');
  await scene.focus();
  await page.keyboard.down('w');
  await expect(scene).not.toHaveAttribute('data-place', start ?? '');
  await page.keyboard.up('w');
  await page.getByTestId('view-PLAN').click();
  await expect(page.getByTestId('plan-board')).toBeVisible();
});

test('a plan that cannot be saved is not lost without a question', async ({ page }) => {
  await page.route('**/api/flat/flats/*/plan', (route) =>
    route.request().method() === 'PUT' ? route.abort() : route.continue(),
  );
  await page.getByTestId('layout-studio').click();
  await expect(page.getByTestId('save-state')).toHaveText('Nie zapisano');
  await page.getByTestId('open-flats').click();
  await page.getByRole('alertdialog').getByRole('button', { name: 'Wróć do edycji' }).click();
  await expect(page.getByTestId('plan-board')).toBeVisible();

  await page.unroute('**/api/flat/flats/*/plan');
  await page.getByTestId('save-again').click();
  await expect(page.getByTestId('save-state')).toHaveText('Zapisane');
});
