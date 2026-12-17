import { expect, test } from '@playwright/test';
import { signUpAndSignIn } from './fixtures';

test('a new user records what they own and sees it on the overview', async ({ page }) => {
  await signUpAndSignIn(page);
  const dialog = page.getByRole('dialog');

  await page.goto('/investments');
  await page.getByRole('button', { name: 'Add Investment' }).first().click();
  await dialog.getByLabel('Asset / Holding Name').fill('Axis Bluechip Fund');
  await dialog.getByLabel('Total Cost').fill('10000');
  await dialog.getByRole('button', { name: 'Record Investment' }).click();
  await expect(dialog).toBeHidden();
  await expect(page.getByRole('cell', { name: 'Axis Bluechip Fund', exact: true })).toBeVisible();

  await page.goto('/savings');
  await page.getByRole('button', { name: 'Add saving' }).first().click();
  await dialog.getByLabel('Type').selectOption({ index: 1 });
  await dialog.getByLabel('Account name').fill('SBI PPF');
  await dialog.getByLabel('Balance').fill('5000');
  await dialog.getByRole('button', { name: 'Save' }).click();
  await expect(dialog).toBeHidden();
  await expect(page.getByRole('cell', { name: 'SBI PPF', exact: true })).toBeVisible();

  await page.goto('/debt');
  await page.getByRole('button', { name: 'Add debt' }).first().click();
  await dialog.getByLabel('Type').selectOption({ index: 1 });
  await dialog.getByLabel('Debt name').fill('HDFC Personal Loan');
  await dialog.getByLabel('Outstanding').fill('2000');
  await dialog.getByLabel('Interest rate').fill('11');
  await dialog.getByRole('button', { name: 'Save' }).click();
  await expect(dialog).toBeHidden();
  await expect(page.getByRole('cell', { name: 'HDFC Personal Loan', exact: true })).toBeVisible();

  await page.goto('/cash-flow');
  await page.getByRole('button', { name: 'Add Income' }).click();
  await dialog.getByLabel('Title / Description').fill('December salary');
  await dialog.getByLabel('Amount').fill('80000');
  await dialog.getByLabel('Category').selectOption({ index: 1 });
  await dialog.getByRole('button', { name: 'Save Transaction' }).click();
  await expect(dialog).toBeHidden();
  await expect(page.getByRole('cell', { name: 'December salary', exact: true })).toBeVisible();

  await page.getByRole('link', { name: 'Overview' }).first().click();
  await expect(page.getByTestId('total-assets')).toHaveText('₹15,000');
  await expect(page.getByTestId('asset-split')).toHaveText('Investments ₹10,000 · Savings ₹5,000');
  await expect(page.getByTestId('total-debts')).toHaveText('₹2,000');
  await expect(page.getByTestId('net-worth')).toHaveText('₹13,000');
  await expect(page.getByTestId('recent')).toContainText('December salary');

  await page.getByRole('button', { name: 'account menu' }).click();
  await page.getByRole('button', { name: 'Sign Out' }).click();
  await expect(page).toHaveURL(/\/login$/);
  await page.goto('/overview');
  await expect(page).toHaveURL(/\/login$/);
});
