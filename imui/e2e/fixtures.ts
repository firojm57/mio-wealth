import fs from 'node:fs';
import path from 'node:path';
import { Page, expect, test as base } from '@playwright/test';

export const PASSWORD = 'Str0ng!Passw0rd';

/** Every page a signed-in user can open, with the name its main heading has. */
export const PAGES = [
  { path: '/overview', heading: 'Wealth Overview' },
  { path: '/investments', heading: 'Investments' },
  { path: '/savings', heading: 'Saving accounts' },
  { path: '/debt', heading: 'Loans and dues' },
  { path: '/cash-flow', heading: 'Cash flow' },
  { path: '/balance', heading: 'Balance' },
  { path: '/account', heading: 'Account' }
];

export function newUserId(): string {
  return `e2e_${Date.now()}_${Math.floor(Math.random() * 1000)}`;
}

/** Signs up through the sign-up page and signs in through the login page. */
export async function signUpAndSignIn(page: Page, userId = newUserId()): Promise<string> {
  await page.goto('/signup');
  await page.getByLabel('First Name').fill('Asha');
  await page.getByLabel('Last Name').fill('Rao');
  await page.getByLabel('Email Address').fill(`${userId}@example.com`);
  await page.getByLabel('User ID / Username').fill(userId);
  await page.getByLabel('Password *', { exact: true }).fill(PASSWORD);
  await page.getByLabel('Confirm Password').fill(PASSWORD);
  await page.getByRole('checkbox', { name: /I agree to the terms of use/ }).check();
  await page.getByRole('button', { name: 'Create Account' }).click();
  await expect(page).toHaveURL(/\/login$/);

  await page.getByLabel('User ID / Account').fill(userId);
  await page.getByLabel('Password').fill(PASSWORD);
  await page.getByRole('button', { name: 'Sign In' }).click();
  await expect(page).toHaveURL(/\/overview$/);
  return userId;
}

/** One signed-in user per run, shared by the read-only checks (a retried test's new worker reuses it). */
export const test = base.extend<object, { signedInState: string }>({
  signedInState: [async ({ browser }, use, workerInfo) => {
    const file = path.join(workerInfo.project.outputDir, 'signed-in.json');
    if (!fs.existsSync(file)) {
      const page = await browser.newPage({ baseURL: workerInfo.project.use.baseURL });
      await signUpAndSignIn(page);
      await page.context().storageState({ path: file });
      await page.close();
    }
    await use(file);
  }, { scope: 'worker' }],
  storageState: ({ signedInState }, use) => use(signedInState)
});

export { expect };
