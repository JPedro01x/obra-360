import { expect, type Page } from '@playwright/test';

export async function acceptTermsIfNeeded(page: Page) {
  const checkbox = page.getByRole('checkbox', { name: /Aceito os Termos de Uso/ });
  const workspace = page.locator('.ws-shell');
  const portal = page.getByRole('heading', { name: 'Portal de relacionamento' });
  await expect(checkbox.or(workspace).or(portal).first()).toBeVisible();
  if (await checkbox.isVisible()) {
    await checkbox.check();
    await page.getByRole('button', { name: 'Continuar', exact: true }).click();
    await expect(checkbox).toBeHidden();
  }
}
