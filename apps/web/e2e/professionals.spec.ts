import { expect, test } from "@playwright/test";
import { admin, signIn } from "./sign-in";

const run = Date.now().toString(36);

test("cadastra um profissional, define os horários e bloqueia uma folga", async ({ page }) => {
  const menu = page.getByRole("navigation", { name: "Principal" });
  await page.goto("/entrar?voltar=/unidades");
  await signIn(page, admin.email, admin.password);
  await page.getByRole("button", { name: "Nova unidade" }).click();
  await page.getByLabel("Nome", { exact: true }).fill(`Norte ${run}`);
  await page.getByRole("button", { name: "Criar unidade" }).click();
  await expect(page.getByText("Unidade criada")).toBeVisible();

  await menu.getByRole("link", { name: "Profissionais" }).click();
  await page.getByRole("button", { name: "Novo profissional" }).click();
  await page.getByLabel("Nome", { exact: true }).fill(`Marta ${run}`);
  await page.getByRole("combobox", { name: "Vínculo" }).click();
  await page.getByRole("option", { name: "Parceiro" }).click();
  await page.getByRole("checkbox", { name: `Norte ${run}` }).check();
  await page.getByRole("button", { name: "Cadastrar profissional" }).click();
  await expect(page.getByRole("heading", { name: `Marta ${run}` })).toBeVisible();

  await page.getByRole("button", { name: `Editar horários em Norte ${run}` }).click();
  await page.getByRole("button", { name: "Segunda, adicionar período" }).click();
  await page.getByLabel("Segunda, início do período 1").fill("09:00");
  await page.getByLabel("Segunda, fim do período 1").fill("12:00");
  await page.getByRole("button", { name: "Segunda, adicionar período" }).click();
  await page.getByLabel("Segunda, início do período 2").fill("11:00");
  await page.getByLabel("Segunda, fim do período 2").fill("18:00");
  await page.getByRole("button", { name: "Repetir de terça a sexta" }).click();
  await page.getByRole("button", { name: "Salvar horários" }).click();
  await expect(page.getByText("Há períodos sobrepostos no mesmo dia.")).toBeVisible();
  for (const day of ["Terça", "Quarta", "Quinta", "Sexta"]) {
    await expect(page.getByLabel(`${day}, início do período 2`)).toHaveValue("11:00");
  }
  await page.getByLabel("Segunda, início do período 2").fill("13:00");
  await page.getByRole("button", { name: "Repetir de terça a sexta" }).click();
  await page.getByRole("button", { name: "Salvar horários" }).click();
  await expect(page.getByText("09:00 às 12:00, 13:00 às 18:00")).toHaveCount(5);

  await page.getByRole("button", { name: "Novo bloqueio" }).click();
  await page.getByLabel("Do dia").fill("2099-12-24");
  await page.getByLabel("Até o dia").fill("2099-12-31");
  await page.getByLabel("Motivo").fill("Férias");
  await page.getByRole("button", { name: "Bloquear", exact: true }).click();
  await expect(page.getByRole("row", { name: "24/12/2099 a 31/12/2099" })).toContainText("Férias");

  await menu.getByRole("link", { name: "Folgas e bloqueios" }).click();
  await page.getByRole("button", { name: "Novo bloqueio" }).click();
  await page.getByRole("combobox", { name: "Unidade" }).click();
  await page.getByRole("option", { name: `Norte ${run}` }).click();
  await page.getByRole("combobox", { name: "Quem não atende" }).click();
  await page.getByRole("option", { name: "Unidade inteira" }).click();
  await page.getByLabel("Do dia").fill("2099-11-02");
  await page.getByRole("checkbox", { name: "Dia inteiro" }).uncheck();
  await page.getByLabel("Das").fill("08:00");
  await page.getByLabel("Até as").fill("12:30");
  await page.getByRole("button", { name: "Bloquear", exact: true }).click();
  const closing = page.getByRole("row", { name: "02/11/2099, 08:00 às 12:30" }).filter({ hasText: run });
  await expect(closing).toContainText("Unidade inteira");
  await closing.getByRole("button", { name: /^Liberar/ }).click();
  await page.getByRole("button", { name: "Liberar período" }).click();
  await expect(closing).toHaveCount(0);

  await menu.getByRole("link", { name: "Auditoria" }).click();
  await expect(
    page.getByRole("row").filter({ hasText: `Alterou os horários de trabalho de Marta ${run}` }),
  ).toContainText("Segunda 09:00 às 12:00, Segunda 13:00 às 18:00");
});
