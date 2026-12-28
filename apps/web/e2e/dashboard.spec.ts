import { expect, test } from "@playwright/test";
import { admin, signIn } from "./sign-in";

test("acompanha o painel, filtra e define a meta de um profissional", async ({ page, request }) => {
  const run = Date.now().toString(36);
  const login = await request.post("/api/v1/auth/login", {
    data: { email: admin.email, password: admin.password, client: "WEB" },
  });
  const headers = { Authorization: `Bearer ${((await login.json()) as { accessToken: string }).accessToken}` };
  const send = async (method: "POST" | "PUT", path: string, data: object) => {
    const response = await request.fetch(`/api/v1${path}`, { method, data, headers });
    expect(response.ok(), await response.text()).toBe(true);
    return ((await response.json()) as { id: string }).id;
  };
  await send("POST", "/units", { name: `Extra ${run}`, timeZone: "America/Sao_Paulo" });
  const unitId = await send("POST", "/units", { name: `Sul ${run}`, timeZone: "America/Sao_Paulo" });
  const categoryId = await send("POST", "/service-categories", { name: `Rosto ${run}` });
  const services = [];
  for (const [name, price] of [["Limpeza", 120], ["Peeling", 200.5]]) {
    services.push(
      await send("POST", "/services", { name: `${name} ${run}`, categoryId, durationMinutes: 30, price }),
    );
  }
  const professionalId = await send("POST", "/professionals", {
    bond: "EMPLOYEE",
    name: `Lia ${run}`,
    unitIds: [unitId],
    serviceIds: services,
  });
  const days = ["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY"];
  await send("PUT", `/professionals/${professionalId}/schedule`, {
    version: 0,
    unitId,
    periods: days.map((day) => ({ day, startsAt: "00:00", endsAt: "23:59" })),
  });
  const clientId = await send("POST", "/clients", { name: `Bia ${run}`, phone: `119${String(Date.now()).slice(-8)}` });
  const today = new Intl.DateTimeFormat("sv-SE", { dateStyle: "short", timeZone: "America/Sao_Paulo" }).format();
  const appointmentId = await send("POST", "/appointments", {
    unitId,
    clientId,
    startsAt: `${today}T00:00`,
    items: services.map((serviceId) => ({ serviceId, professionalId })),
  });
  for (const [version, status] of ["IN_PROGRESS", "COMPLETED"].entries()) {
    await send("PUT", `/appointments/${appointmentId}/status`, { version, status });
  }

  await page.goto("/entrar?voltar=/painel");
  await signIn(page, admin.email, admin.password);
  await expect(page.getByRole("heading", { name: "Contas e caixa" })).toBeVisible();
  await page.getByRole("button", { name: "Hoje" }).click();
  await page.getByRole("combobox", { name: "Profissional" }).click();
  await page.getByRole("option", { name: `Lia ${run}` }).click();
  await expect(page.getByRole("region", { name: "Profissionais com maior faturamento" })).toContainText("R$ 320,50");
  await expect(page.getByRole("region", { name: "Agendamentos" }).getByRole("listitem").nth(3)).toContainText("1");
  await expect(page.getByRole("heading", { name: "Contas e caixa" })).toBeHidden();
  await page.getByRole("combobox", { name: "Serviço" }).click();
  await page.getByRole("option", { name: `Peeling ${run}` }).click();
  await expect(page.getByRole("region", { name: "Serviços mais realizados" })).toContainText("R$ 200,50");
  await page.getByText("Ver em tabela").click();
  await expect(page.getByRole("table", { name: "Faturamento" })).toContainText("R$ 200,50");

  await page.getByRole("button", { name: `Mudar a meta de Lia ${run} em Sul ${run}` }).click();
  const dialog = page.getByRole("dialog");
  await dialog.getByLabel("Faturamento por mês, em reais").fill("641");
  await dialog.getByLabel("Atendimentos por mês").fill("1");
  await dialog.getByRole("button", { name: "Salvar meta" }).click();
  const goal = page
    .getByRole("region", { name: "Metas dos profissionais" })
    .getByRole("listitem")
    .filter({ hasText: `Lia ${run}` });
  await expect(goal).toContainText("R$ 320,50 de R$ 641,00 (50%)");
  await expect(goal).toContainText("1 de 1 (100%)");
  await page.goto("/auditoria");
  await expect(page.getByRole("row").filter({ hasText: "Mudou a meta mensal de" }).first()).toContainText("R$ 641,00");
});
