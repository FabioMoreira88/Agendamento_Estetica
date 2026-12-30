import { expect, test } from "@playwright/test";
import { admin, signIn } from "./sign-in";

test("cadastra um pacote, vende, usa uma sessão na chegada, prorroga e cancela com crédito", async ({ page, request }) => {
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
  // Com uma unidade só, o cadastro não pergunta de qual delas é o pacote.
  await send("POST", "/units", { name: `Outra ${run}`, timeZone: "America/Sao_Paulo" });
  const unitId = await send("POST", "/units", { name: `Sul ${run}`, timeZone: "America/Sao_Paulo" });
  const categoryId = await send("POST", "/service-categories", { name: `Rosto ${run}` });
  const serviceId = await send("POST", "/services", { name: `Peeling ${run}`, categoryId, durationMinutes: 30, price: 150 });
  const professionalId = await send("POST", "/professionals", {
    bond: "EMPLOYEE",
    name: `Bia ${run}`,
    unitIds: [unitId],
    serviceIds: [serviceId],
  });
  const days = ["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY"];
  await send("PUT", `/professionals/${professionalId}/schedule`, {
    version: 0,
    unitId,
    periods: days.map((day) => ({ day, startsAt: "00:00", endsAt: "23:59" })),
  });
  const clientId = await send("POST", "/clients", { name: `Lia ${run}`, phone: `119${String(Date.now()).slice(-8)}` });
  const today = new Intl.DateTimeFormat("sv-SE", { dateStyle: "short", timeZone: "America/Sao_Paulo" }).format();
  const appointmentId = await send("POST", "/appointments", {
    unitId,
    clientId,
    startsAt: `${today}T00:00`,
    items: [{ serviceId, professionalId }],
  });

  const dialog = page.getByRole("dialog");
  const choose = async (field: string, option: string) => {
    await dialog.getByRole("combobox", { name: field }).click();
    await page.getByRole("option", { name: option }).click();
  };
  await page.goto("/entrar?voltar=/pacotes/modelos");
  await signIn(page, admin.email, admin.password);
  await page.getByRole("button", { name: "Novo pacote" }).click();
  await choose("Unidade", `Sul ${run}`);
  await dialog.getByLabel("Nome").fill(`Pele nova ${run}`);
  await dialog.getByLabel("Validade em dias").fill("90");
  await choose("Serviço", `Peeling ${run}`);
  await dialog.getByLabel("Sessões").fill("4");
  await dialog.getByLabel("Preço de todas, em reais").fill("400");
  await dialog.getByRole("button", { name: "Salvar pacote" }).click();
  await expect(page.getByRole("listitem").filter({ hasText: `Pele nova ${run}` })).toContainText("Avulso: R$ 600,00");

  await page.goto(`/clientes/${clientId}`);
  await page.getByRole("button", { name: "Vender pacote" }).click();
  await choose("Pacote", `Pele nova ${run}`);
  await expect(dialog.getByText("R$ 400,00, com validade de 90 dias")).toBeVisible();
  await expect(dialog.getByText(`Vendido e usado em Sul ${run}`)).toBeVisible();
  await dialog.getByRole("button", { name: "Vender" }).click();
  await expect(page.getByText(`Peeling ${run} (4 sessões)`)).toBeVisible();
  await page.getByRole("button", { name: "Registrar pagamento" }).click();
  await choose("Forma de pagamento", "Pix");
  await expect(dialog.getByLabel("Valor em reais")).toHaveValue("400,00");
  await dialog.getByRole("button", { name: "Registrar" }).click();
  await expect(page.getByText("Paga", { exact: true })).toBeVisible();

  await page.goto(`/agenda/${appointmentId}`);
  await expect(page.getByText("Na chegada, vai usar sessões de pacote")).toBeVisible();
  await page.getByRole("button", { name: "Registrar chegada" }).click();
  await expect(page.getByText("Sessões de pacote usadas")).toBeVisible();
  await expect(page.getByRole("link", { name: "Receber pagamento" })).toHaveCount(0);
  await page.getByRole("link", { name: `Pele nova ${run}` }).click();
  await expect(page.getByText("1 de 4 usadas")).toBeVisible();

  await page.getByRole("button", { name: "Prorrogar" }).click();
  await dialog.getByLabel("Nova validade").fill(`${Number(today.slice(0, 4)) + 2}-01-31`);
  await dialog.getByLabel("Motivo").fill("Viagem longa");
  await dialog.getByRole("button", { name: "Prorrogar" }).click();
  await expect(page.getByText("Viagem longa")).toBeVisible();

  await page.getByRole("button", { name: "Cancelar pacote" }).click();
  await expect(dialog.getByText("R$ 300,00")).toBeVisible();
  await dialog.getByLabel("Motivo").fill("Mudou de cidade");
  await dialog.getByRole("button", { name: "Cancelar pacote" }).click();
  await expect(page.getByText("Cancelado", { exact: true })).toBeVisible();
  await page.getByRole("link", { name: "Ver conta" }).click();
  await expect(page.getByText("Sessões não usadas, canceladas")).toBeVisible();
  await expect(page.getByText("Virou crédito: Cancelamento do pacote: Mudou de cidade")).toBeVisible();
  await page.goto(`/clientes/${clientId}`);
  await expect(page.getByRole("region", { name: "Crédito" })).toContainText("R$ 300,00");
});
