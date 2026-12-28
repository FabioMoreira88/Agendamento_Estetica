import { readFile } from "node:fs/promises";
import { expect, test } from "@playwright/test";
import { admin, signIn } from "./sign-in";

test("filtra um relatório e baixa em Excel e PDF", async ({ page, request }) => {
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
  const clientId = await send("POST", "/clients", { name: `Bia ${run}`, phone: `118${String(Date.now()).slice(-8)}` });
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

  await page.goto("/entrar?voltar=/relatorios");
  await signIn(page, admin.email, admin.password);
  await expect(page.getByRole("main").getByRole("listitem")).toHaveCount(15);
  await page.getByRole("link", { name: "Serviços realizados" }).click();
  await page.getByRole("combobox", { name: "Profissional" }).click();
  await page.getByRole("option", { name: `Lia ${run}` }).click();
  const table = page.getByRole("table", { name: "Serviços realizados" });
  await expect(table.getByRole("row").last()).toContainText("R$ 320,50");
  await page.getByRole("combobox", { name: "Serviço" }).click();
  await page.getByRole("option", { name: `Peeling ${run}` }).click();
  await expect(table.getByRole("row").last()).toContainText("R$ 200,50");
  await expect(table).toContainText(`Bia ${run}`);
  await expect(table).not.toContainText(`Limpeza ${run}`);

  for (const [button, extension, signature] of [["Baixar Excel", "xlsx", "PK"], ["Baixar PDF", "pdf", "%PDF"]] as const) {
    const waiting = page.waitForEvent("download");
    await page.getByRole("button", { name: button }).click();
    const file = await waiting;
    expect(file.suggestedFilename()).toMatch(new RegExp(`^Serviços realizados .*\\.${extension}$`));
    expect((await readFile(await file.path())).subarray(0, signature.length).toString()).toBe(signature);
  }
  await page.goto("/auditoria");
  await expect(page.getByRole("row").filter({ hasText: "Baixou o relatório" }).first()).toContainText("Arquivo: PDF");
});
