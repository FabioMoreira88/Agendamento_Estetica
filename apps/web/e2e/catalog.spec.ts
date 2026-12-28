import { expect, test } from "@playwright/test";
import { admin, signIn } from "./sign-in";

const run = Date.now().toString(36);

test("cadastra tipo, sala, categoria e serviço, e audita a mudança de preço", async ({ page }) => {
  const menu = page.getByRole("navigation", { name: "Principal" });
  await page.goto("/entrar?voltar=/unidades");
  await signIn(page, admin.email, admin.password);
  await page.getByRole("button", { name: "Nova unidade" }).click();
  await page.getByLabel("Nome", { exact: true }).fill(`Centro ${run}`);
  await page.getByRole("button", { name: "Criar unidade" }).click();
  await expect(page.getByText("Unidade criada")).toBeVisible();

  await menu.getByRole("link", { name: "Salas e equipamentos" }).click();
  await page.getByRole("button", { name: "Tipos" }).click();
  await page.getByLabel("Novo tipo").fill(`Sala facial ${run}`);
  await page.getByRole("button", { name: "Adicionar" }).click();
  await expect(page.getByRole("button", { name: `Renomear Sala facial ${run}` })).toBeVisible();
  await page.keyboard.press("Escape");
  await page.getByRole("button", { name: "Nova sala ou equipamento" }).click();
  await page.getByLabel("Nome", { exact: true }).fill(`Sala 1 ${run}`);
  await page.getByRole("dialog").getByRole("combobox", { name: "Tipo" }).click();
  await page.getByRole("option", { name: `Sala facial ${run}` }).click();
  await page.getByRole("dialog").getByRole("combobox", { name: "Unidade" }).click();
  await page.getByRole("option", { name: `Centro ${run}` }).click();
  await page.getByRole("button", { name: "Salvar" }).click();
  await expect(page.getByText("Cadastro salvo")).toBeVisible();

  await menu.getByRole("link", { name: "Serviços" }).click();
  await page.getByRole("button", { name: "Categorias" }).click();
  await page.getByLabel("Nova categoria").fill(`Faciais ${run}`);
  await page.getByRole("button", { name: "Adicionar" }).click();
  await expect(page.getByRole("button", { name: `Renomear Faciais ${run}` })).toBeVisible();
  await page.keyboard.press("Escape");
  await page.getByRole("button", { name: "Novo serviço" }).click();
  await page.getByLabel("Nome", { exact: true }).fill(`Limpeza de pele ${run}`);
  await page.getByRole("dialog").getByRole("combobox", { name: "Categoria" }).click();
  await page.getByRole("option", { name: `Faciais ${run}` }).click();
  await page.getByLabel("Duração em minutos").fill("90");
  await page.getByLabel("Preço em reais").fill("1.149,90");
  await page.getByRole("combobox", { name: "Comissão" }).click();
  await page.getByRole("option", { name: "Porcentagem do preço" }).click();
  await page.getByLabel("Comissão em %").fill("40");
  await page.getByRole("checkbox", { name: `Sala facial ${run}` }).check();
  await page.getByRole("button", { name: "Criar serviço" }).click();

  await page.getByRole("searchbox").fill(`limpeza de pele ${run}`);
  const row = page.getByRole("row", { name: `Limpeza de pele ${run}` });
  await expect(row).toContainText("1 h 30 min");
  await expect(row).toContainText(`Sala facial ${run}`);
  await expect(row).toContainText("1.149,90");
  await expect(row).toContainText("40%");

  await row.getByRole("button", { name: /^Editar/ }).click();
  await expect(page.getByLabel("Preço em reais")).toHaveValue("1.149,90");
  await page.getByLabel("Preço em reais").fill("99");
  await page.getByRole("button", { name: "Salvar serviço" }).click();
  await expect(row).toContainText("99,00");

  await menu.getByRole("link", { name: "Auditoria" }).click();
  const log = page.getByRole("row").filter({ hasText: `Editou o serviço Limpeza de pele ${run}` });
  await expect(log).toContainText(/Preço: de R\$\s1\.149,90 para R\$\s99,00/);
});
