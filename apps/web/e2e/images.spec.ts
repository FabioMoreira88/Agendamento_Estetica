import { expect, test } from "@playwright/test";
import { LOGO } from "./logo";
import { admin, signIn } from "./sign-in";

const run = Date.now().toString(36);
test("a imagem da unidade é enviada pelo menu e removida pelo cadastro", async ({ page }) => {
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
  await file.setInputFiles(LOGO);
  await expect(page.getByRole("img", { name: `Imagem de ${unit}` })).toBeVisible();

  // A mesma imagem aparece no cadastro da unidade, e a remoção só vale depois de salvar.
  await page.getByRole("navigation", { name: "Principal" }).getByRole("link", { name: "Unidades" }).click();
  await page.getByRole("button", { name: `Editar ${unit}` }).click();
  const image = page.getByRole("dialog").getByRole("img", { name: `Imagem de ${unit}` });
  await expect(image).toBeVisible();
  await page.getByRole("button", { name: `Remover imagem de ${unit}` }).click();
  await expect(image).toHaveCount(0);
  await page.getByRole("button", { name: "Salvar unidade" }).click();
  await expect(page.getByRole("dialog")).toHaveCount(0);
  await page.getByRole("button", { name: `Editar ${unit}` }).click();
  await expect(page.getByRole("button", { name: `Enviar imagem de ${unit}` })).toBeVisible();
  await expect(image).toHaveCount(0);
});
