import { expect, test } from "@playwright/test";
import { admin, signIn } from "./sign-in";

const run = Date.now().toString(36);
/** Um quadrado roxo de 2 pixels. */
const PNG = Buffer.from(
  "iVBORw0KGgoAAAANSUhEUgAAAAIAAAACCAIAAAD91JpzAAAAFklEQVR4nGOs0opgYGBgYmBgYGBgAAAMHAEAsLKPZgAAAABJRU5ErkJggg==",
  "base64",
);

test("a imagem da unidade aparece no topo e pode ser removida", async ({ page }) => {
  const unit = `Imagem ${run}`;
  await page.goto("/entrar?voltar=/unidades");
  await signIn(page, admin.email, admin.password);
  await page.getByRole("button", { name: "Nova unidade" }).click();
  await page.getByLabel("Nome", { exact: true }).fill(unit);
  await page.getByRole("button", { name: "Criar unidade" }).click();
  await expect(page.getByRole("cell", { name: unit, exact: true })).toBeVisible();

  await page.getByRole("navigation", { name: "Principal" }).getByRole("link", { name: "Imagens" }).click();
  const file = page.getByLabel(`Arquivo da imagem de ${unit}`);
  await file.setInputFiles({ name: "texto.png", mimeType: "image/png", buffer: Buffer.from("não é imagem") });
  await expect(page.getByText("Não foi possível abrir este arquivo.")).toBeVisible();
  await file.setInputFiles({ name: "logo.png", mimeType: "image/png", buffer: PNG });
  await expect(page.getByRole("img", { name: `Imagem de ${unit}` })).toBeVisible();

  await page.getByRole("combobox", { name: "Unidade" }).click();
  await page.getByRole("option", { name: unit }).click();
  const top = page.getByRole("banner").locator("img");
  await expect(top).toBeVisible();
  expect(await top.evaluate((image: HTMLImageElement) => image.naturalWidth)).toBeGreaterThan(0);

  await page.getByRole("button", { name: `Remover imagem de ${unit}` }).click();
  await expect(page.getByRole("img", { name: `Imagem de ${unit}` })).toHaveCount(0);
});
