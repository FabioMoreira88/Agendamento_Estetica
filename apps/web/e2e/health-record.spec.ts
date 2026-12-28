import { expect, test } from "@playwright/test";
import { admin, signIn } from "./sign-in";

const run = Date.now().toString().slice(-8);

test("a ficha de saúde pede consentimento, guarda versões e registra quem abriu", async ({ page }) => {
  await page.goto("/entrar?voltar=/termos");
  await signIn(page, admin.email, admin.password);
  await page.getByRole("button", { name: /: Dados de saúde$/ }).click();
  await page.getByLabel("Texto do termo").fill(`Autorizo guardar meus dados de saúde. ${run}`);
  await page.getByRole("button", { name: /^Publicar versão/ }).click();
  await expect(page.getByText(`Autorizo guardar meus dados de saúde. ${run}`)).toBeVisible();

  const menu = page.getByRole("navigation", { name: "Principal" });
  await menu.getByRole("link", { name: "Clientes" }).click();
  await page.getByRole("button", { name: "Novo cliente" }).click();
  await page.getByLabel("Nome", { exact: true }).fill(`Nina ${run}`);
  await page.getByLabel("Telefone", { exact: true }).fill(`(21) 9${run.slice(0, 4)}-${run.slice(4)}`);
  await page.getByRole("button", { name: "Cadastrar cliente" }).click();
  await page.getByRole("link", { name: "Ficha de saúde" }).click();
  await expect(page.getByText("O cliente ainda não autorizou")).toBeVisible();

  await page.getByRole("main").getByRole("link", { name: "Cliente" }).click();
  await page.getByRole("button", { name: "Ler e registrar: Dados de saúde" }).click();
  await page.getByRole("button", { name: "O cliente aceitou" }).click();
  await expect(page.getByText(/^Aceito em/)).toBeVisible();
  await page.getByRole("link", { name: "Ficha de saúde" }).click();
  await page.getByRole("button", { name: "Preencher" }).click();
  await page.getByLabel("Alergias").fill("Látex");
  await page.getByRole("button", { name: "Salvar ficha" }).click();
  await page.getByRole("button", { name: "Atualizar" }).click();
  await page.getByLabel("Alergias").fill("Látex e níquel");
  await page.getByRole("combobox", { name: "Gestação ou amamentação" }).click();
  await page.getByRole("option", { name: "Gestante" }).click();
  await page.getByRole("button", { name: "Salvar ficha" }).click();
  const current = page.getByRole("region", { name: "Ficha atual" });
  await expect(current).toContainText("Látex e níquel");
  await expect(current).toContainText("Gestante");
  await expect(page.getByRole("heading", { name: "Versões anteriores" })).toBeVisible();
  await page.reload();
  await expect(current).toContainText("Látex e níquel");

  await page.getByRole("button", { name: "Apagar ficha" }).click();
  await page.getByRole("button", { name: "Apagar de vez" }).click();
  await expect(page.getByText("Ficha ainda não preenchida.")).toBeVisible();

  await menu.getByRole("link", { name: "Auditoria" }).click();
  for (const action of ["Abriu", "Salvou", "Apagou"]) {
    await expect(
      page.getByRole("row").filter({ hasText: `${action} a ficha de saúde de Nina ${run}` }).first(),
    ).toBeVisible();
  }
});
