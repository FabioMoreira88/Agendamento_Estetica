import { expect, test } from "@playwright/test";
import { admin, signIn } from "./sign-in";

const run = Date.now().toString().slice(-8);

test("cadastra um cliente, avisa sobre telefone repetido e registra um consentimento", async ({ page }) => {
  await page.goto("/entrar?voltar=/termos");
  await signIn(page, admin.email, admin.password);
  await page.getByRole("button", { name: /: Uso de imagem$/ }).click();
  await page.getByLabel("Texto do termo").fill(`Autorizo o uso da minha imagem. ${run}`);
  await page.getByRole("button", { name: /^Publicar versão/ }).click();
  await expect(page.getByText(`Autorizo o uso da minha imagem. ${run}`)).toBeVisible();

  await page.getByRole("navigation", { name: "Principal" }).getByRole("link", { name: "Clientes" }).click();
  await page.getByRole("button", { name: "Novo cliente" }).click();
  await page.getByLabel("Nome", { exact: true }).fill(`Lívia ${run}`);
  await page.getByLabel("Telefone", { exact: true }).fill(`(11) 9${run.slice(0, 4)}-${run.slice(4)}`);
  await page.getByRole("button", { name: "Cadastrar cliente" }).click();
  await expect(page.getByRole("heading", { name: `Lívia ${run}` })).toBeVisible();

  await page.getByRole("button", { name: "Ler e registrar: Uso de imagem" }).click();
  await expect(page.getByRole("region", { name: "Texto do termo" })).toContainText(run);
  await page.getByRole("button", { name: "O cliente aceitou" }).click();
  await expect(page.getByText(/^Aceito em/)).toBeVisible();

  await page.getByRole("main").getByRole("link", { name: "Clientes" }).click();
  await page.getByRole("button", { name: "Novo cliente" }).click();
  await page.getByLabel("Nome", { exact: true }).fill(`Filha ${run}`);
  await page.getByLabel("WhatsApp", { exact: true }).fill(`119${run}`);
  await page.getByRole("button", { name: "Cadastrar cliente" }).click();
  await expect(page.getByText(`Este telefone já é de Lívia ${run}.`)).toBeVisible();
  await page.getByRole("button", { name: "Salvar mesmo assim" }).click();
  await expect(page.getByRole("heading", { name: `Filha ${run}` })).toBeVisible();

  await page.getByRole("main").getByRole("link", { name: "Clientes" }).click();
  await page.getByRole("searchbox").fill(`9${run}`);
  await expect(page.getByRole("row").filter({ hasText: run })).toHaveCount(2);
});
