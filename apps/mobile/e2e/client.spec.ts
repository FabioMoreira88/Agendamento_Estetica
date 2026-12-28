import { randomUUID } from "node:crypto";
import { createUnit, expect, readCode, signInAsAdmin, test } from "./setup";

test("o cliente cria a conta, agenda, remarca e cancela", async ({ page, request }) => {
  const admin = await signInAsAdmin(request);
  const { unit, service, professional } = await createUnit(admin);
  const email = `cliente-${randomUUID()}@teste.local`;
  const password = "uma frase comprida";

  await page.goto("/");
  await page.getByRole("button", { name: "Criar conta" }).click();
  await expect(page.getByText("Informe seu e-mail.")).toBeVisible();
  await page.getByLabel("E-mail").last().fill(email);
  await page.getByRole("button", { name: "Receber código" }).click();
  await page.getByLabel("Código").fill(await readCode(request, email));
  await page.getByLabel("Nome completo").fill("Clara Mendes");
  await page.getByLabel("Celular com DDD").fill("11955556666");
  await page.getByLabel("Crie uma senha").fill(password);
  await page.getByRole("button", { name: "Criar conta" }).last().click();
  await expect(page.getByText("Olá, Clara")).toBeVisible();
  await expect(page.getByText("Você não tem horários marcados.")).toBeVisible();

  await page.getByRole("button", { name: "Agendar horário" }).click();
  // Com uma unidade só, o aplicativo não pergunta qual.
  const unitOption = page.getByRole("radio", { name: unit });
  await expect(page.getByRole("checkbox").first()).toBeVisible();
  if (await unitOption.isVisible()) await unitOption.click();
  await page.getByRole("checkbox", { name: service }).click();
  await expect(page.getByText("R$ 150,00, 1 h").last()).toBeVisible();
  await page.getByRole("button", { name: "Escolher horário" }).click();
  await page.getByRole("radio", { name: / de / }).nth(2).click();
  await page.getByRole("button", { name: "10:00", exact: true }).click();
  await expect(page.getByText(`${service} com ${professional}`)).toBeVisible();
  await page.getByRole("button", { name: "Pedir este horário" }).click();
  await expect(page.getByText("Aguardando confirmação").last()).toBeVisible();
  await expect(page.getByText(/às 10:00/).last()).toBeVisible();

  await page.getByRole("button", { name: "Remarcar" }).click();
  await page.getByRole("radio", { name: / de / }).nth(3).click();
  await page.getByRole("button", { name: "14:30", exact: true }).click();
  await page.getByRole("button", { name: "Remarcar para este horário" }).click();
  await expect(page.getByText(/às 14:30/).last()).toBeVisible();

  await page.getByRole("button", { name: "Cancelar horário" }).click();
  await page.getByLabel("Motivo (opcional)").fill("Vou viajar");
  await page.getByRole("button", { name: "Cancelar horário" }).last().click();
  await expect(page.getByText("Cancelado").last()).toBeVisible();
  await expect(page.getByRole("button", { name: "Remarcar" })).toBeHidden();

  // A sessão continua depois de fechar e abrir. Sair apaga tudo o que estava na tela.
  await page.goto("/historico");
  await expect(page.getByRole("button", { name: new RegExp(`${service}.*Cancelado`) })).toBeVisible();
  await page.goto("/perfil");
  await page.getByRole("button", { name: "Sair" }).click();
  await page.getByLabel("E-mail").fill(email);
  await page.getByLabel("Senha", { exact: true }).fill("senha errada mesmo");
  await page.getByRole("button", { name: "Entrar" }).click();
  await expect(page.getByRole("alert")).toBeVisible();
  await page.getByLabel("Senha", { exact: true }).fill(password);
  await page.getByRole("button", { name: "Entrar" }).click();
  await expect(page.getByText("Olá, Clara")).toBeVisible();
});

test("quem é da equipe recebe a orientação de usar o sistema web", async ({ page }) => {
  await page.goto("/");
  await page.getByLabel("E-mail").fill(process.env.ADMIN_EMAIL!);
  await page.getByLabel("Senha", { exact: true }).fill(process.env.ADMIN_PASSWORD!);
  await page.getByRole("button", { name: "Entrar" }).click();
  await expect(page.getByText("use o sistema no navegador")).toBeVisible();
});
