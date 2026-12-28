import { randomUUID } from "node:crypto";
import type { Page } from "@playwright/test";
import { createStaff, createUnit, expect, signInAsAdmin, test, type Admin } from "./setup";

type Role = { code: string; version: number; permissions: string[] };

async function signIn(page: Page, email: string, password: string) {
  await page.goto("/");
  await page.getByLabel("E-mail").fill(email);
  await page.getByLabel("Senha", { exact: true }).fill(password);
  await page.getByRole("button", { name: "Entrar" }).click();
}

/** Muda o perfil Profissional como em Perfis, no sistema web. */
async function letProfessionalsBlock(admin: Admin, allowed: boolean) {
  const roles: Role[] = await admin("GET", "/roles");
  const { version, permissions } = roles.find(({ code }) => code === "PROFESSIONAL")!;
  const others = permissions.filter((code) => code !== "schedule-block:own");
  await admin("PUT", "/roles/PROFESSIONAL/permissions", {
    version,
    permissions: allowed ? [...others, "schedule-block:own"] : others,
  });
}

test("a profissional atende, consulta o cliente e a comissão, e bloqueia a agenda", async ({ page, request }) => {
  const admin = await signInAsAdmin(request);
  await letProfessionalsBlock(admin, false);
  const ana = { name: "Ana Lima", email: `ana-${randomUUID()}@teste.local`, password: "uma frase comprida" };
  const { unitId, serviceId, professionalId, service } = await createUnit(admin, (unit) =>
    createStaff(admin, request, ana, { role: "PROFESSIONAL", unitId: unit }),
  );
  const client = await admin("POST", "/clients", { name: `Clara ${randomUUID().slice(0, 8)}`, preferences: "Música baixa" });
  await admin("POST", "/commission-rules", { professionalId, type: "PERCENT", value: 40 });
  const today = new Intl.DateTimeFormat("en-CA", { timeZone: "America/Sao_Paulo" }).format(new Date());
  await admin("POST", "/appointments", {
    unitId,
    clientId: client.id,
    startsAt: `${today}T00:00`,
    items: [{ serviceId, professionalId }],
  });

  await signIn(page, ana.email, ana.password);
  await expect(page.getByText(/^Hoje, /)).toBeVisible();
  // Bloquear a agenda depende de uma permissão que o perfil não tem no início.
  await expect(page.getByRole("button", { name: "Bloquear horário" })).toBeHidden();
  await page.getByRole("button", { name: new RegExp(`${client.name}.*Pendente`) }).click();
  await expect(page.getByText("Música baixa")).toBeVisible();
  await page.getByRole("button", { name: "Iniciar atendimento" }).click();
  await page.getByRole("button", { name: "Concluir atendimento" }).click();
  await expect(page.getByText("O atendimento inteiro terminou?")).toBeVisible();
  await page.getByRole("button", { name: "Concluir atendimento" }).last().click();
  await expect(page.getByText("Concluído").last()).toBeVisible();
  await page.getByRole("button", { name: "Ficha de saúde" }).click();
  await expect(page.getByText("O cliente ainda não autorizou")).toBeVisible();

  await page.goto("/profissional/clientes");
  await page.getByLabel("Procurar pelo nome").fill(client.name.toLowerCase());
  await page.getByRole("button", { name: client.name }).click();
  await expect(page.getByRole("button", { name: new RegExp(`${service}.*Concluído`) })).toBeVisible();
  await page.goto("/profissional/comissoes");
  await expect(page.getByText("sobre R$ 150,00")).toBeVisible();
  await expect(page.getByText("R$ 60,00").first()).toBeVisible();

  await letProfessionalsBlock(admin, true);
  // A permissão nova vale na próxima renovação da sessão, que acontece ao abrir o aplicativo.
  await page.goto("/");
  await page.getByRole("button", { name: "Bloquear horário" }).click();
  await page.getByLabel("Início").fill("1200");
  await page.getByLabel("Fim").fill("1300");
  await page.getByLabel("Motivo (opcional)").fill("Almoço");
  await page.getByRole("button", { name: "Bloquear", exact: true }).click();
  await page.getByRole("button", { name: "Voltar para a agenda" }).click();
  await page.getByRole("button", { name: "Agenda bloqueada, 12:00 às 13:00" }).click();
  await page.getByRole("button", { name: "Liberar agenda" }).click();
  await expect(page.getByRole("button", { name: /^Agenda bloqueada/ })).toBeHidden();
  await letProfessionalsBlock(admin, false);
});

test("quem não atende clientes recebe a orientação de usar o sistema web", async ({ page }) => {
  await signIn(page, process.env.ADMIN_EMAIL!, process.env.ADMIN_PASSWORD!);
  await expect(page.getByText("use o sistema no navegador")).toBeVisible();
});
