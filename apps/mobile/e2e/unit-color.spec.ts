import { randomUUID } from "node:crypto";
import { createUnit, expect, readCode, signInAsAdmin, test } from "./setup";

const PURPLE = "rgb(122, 43, 86)";
const BLUE = "rgb(6, 104, 164)";

test("o aplicativo fica na cor da unidade que o cliente escolhe", async ({ page, request }) => {
  const admin = await signInAsAdmin(request);
  const blue = await createUnit(admin);
  const purple = await createUnit(admin);
  await admin("PATCH", `/units/${blue.unitId}`, { version: 0, color: "BLUE" });

  const email = `cliente-${randomUUID()}@teste.local`;
  await page.goto("/");
  await page.getByRole("button", { name: "Criar conta" }).click();
  await expect(page.getByText("Informe seu e-mail.")).toBeVisible();
  await page.getByLabel("E-mail").last().fill(email);
  await page.getByRole("button", { name: "Receber código" }).click();
  await page.getByLabel("Código").fill(await readCode(request, email));
  await page.getByLabel("Nome completo").fill("Clara Mendes");
  await page.getByLabel("Celular com DDD").fill("11955556667");
  await page.getByLabel("Crie uma senha").fill("uma frase comprida");
  await page.getByRole("button", { name: "Criar conta" }).last().click();

  await page.getByRole("button", { name: "Agendar horário" }).click();
  const next = page.getByRole("button", { name: "Escolher horário" });
  await page.getByRole("radio", { name: blue.unit }).click();
  await expect(next).toHaveCSS("background-color", BLUE);
  await page.getByRole("radio", { name: purple.unit }).click();
  await expect(next).toHaveCSS("background-color", PURPLE);
});
