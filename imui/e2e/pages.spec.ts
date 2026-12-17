import AxeBuilder from '@axe-core/playwright';
import { PAGES, expect, test } from './fixtures';

const SIGNED_OUT = [{ path: '/login', heading: 'Mio Wealth' }, { path: '/signup', heading: 'Create an Account' }];

test.describe('every page', () => {
  for (const { path, heading } of PAGES) {
    test(`${path} survives a reload`, async ({ page }) => {
      await page.goto(path);
      await page.reload();
      await expect(page).toHaveURL(new RegExp(`${path}$`));
      await expect(page.getByRole('heading', { level: 1, name: heading })).toBeAttached();
    });

    test(`${path} has no serious accessibility violations`, async ({ page }) => {
      await page.goto(path);
      await expect(page.getByRole('heading', { level: 1, name: heading })).toBeAttached();
      await page.waitForLoadState('networkidle');
      const { violations } = await new AxeBuilder({ page }).analyze();
      const blocking = violations.filter(v => v.impact === 'serious' || v.impact === 'critical');
      expect(blocking.map(v => `${v.id}: ${v.nodes.map(n => n.target.join(' ')).join(', ')}`)).toEqual([]);
    });
  }
});

test.describe('on a phone', () => {
  for (const size of [{ width: 360, height: 740 }, { width: 390, height: 844 }]) {
    test.describe(`${size.width}×${size.height}`, () => {
      test.use({ viewport: size });

      for (const { path, heading } of PAGES) {
        test(`${path} fits the screen`, async ({ page }) => {
          await page.goto(path);
          await expect(page.getByRole('heading', { level: 1, name: heading })).toBeAttached();
          await page.waitForLoadState('networkidle');
          expect(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth)).toBe(true);
        });
      }

      test('the menu opens and closes', async ({ page }) => {
        await page.goto('/overview');
        const drawerLink = page.getByRole('link', { name: 'Savings', exact: true });
        await page.getByRole('button', { name: 'Open menu' }).click();
        await expect(drawerLink).toBeVisible();
        await page.getByRole('button', { name: 'Close menu' }).click();
        await expect(drawerLink).toBeHidden();
      });
    });
  }
});

test.describe('signed out', () => {
  test.use({ storageState: { cookies: [], origins: [] } });

  for (const { path, heading } of SIGNED_OUT) {
    test(`${path} fits a phone and has no serious accessibility violations`, async ({ page }) => {
      await page.setViewportSize({ width: 360, height: 740 });
      await page.goto(path);
      await expect(page.getByRole('heading', { level: 1, name: heading })).toBeVisible();
      expect(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth)).toBe(true);
      const { violations } = await new AxeBuilder({ page }).analyze();
      expect(violations.filter(v => v.impact === 'serious' || v.impact === 'critical').map(v => v.id)).toEqual([]);
    });
  }
});
