import { expect, test, type APIRequestContext } from "@playwright/test";
import { admin, signIn } from "./sign-in";

const run = Date.now().toString(36);
const client = `Clara ${run}`;

/** Cliente com atendimento hoje. Os cadastros já têm os próprios testes, então aqui vão direto pela API. */
async function prepare(request: APIRequestContext): Promise<string> {
  const login = await request.post("/api/v1/auth/login", {
    data: { email: admin.email, password: admin.password, client: "WEB" },
  });
  const { accessToken } = await login.json();
  const send = async (method: "POST" | "PUT", path: string, data: object) => {
    const response = await request.fetch(`/api/v1${path}`, {
      method,
      data,
      headers: { Authorization: `Bearer ${accessToken}` },
    });
    expect(response.ok(), await response.text()).toBe(true);
    return ((await response.json()) as { id: string }).id;
  };
  const unitId = await send("POST", "/units", { name: `Norte ${run}`, timeZone: "America/Sao_Paulo" });
  const categoryId = await send("POST", "/service-categories", { name: `Corpo ${run}` });
  const serviceId = await send("POST", "/services", {
    name: `Drenagem ${run}`,
    categoryId,
    durationMinutes: 30,
    price: 200,
  });
  const professionalId = await send("POST", "/professionals", {
    name: `Ana ${run}`,
    unitIds: [unitId],
    serviceIds: [serviceId],
  });
  await send("PUT", `/professionals/${professionalId}/schedule`, {
    version: 0,
    unitId,
    periods: ["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY"].map((day) => ({
      day,
      startsAt: "00:00",
      endsAt: "23:59",
    })),
  });
  const clientId = await send("POST", "/clients", { name: client, phone: `117${String(Date.now()).slice(-8)}` });
  const today = new Intl.DateTimeFormat("sv-SE", { dateStyle: "short", timeZone: "America/Sao_Paulo" }).format();
  return send("POST", "/appointments", {
    unitId,
    clientId,
    startsAt: `${today}T00:00`,
    items: [{ serviceId, professionalId }],
  });
}

test("abre a conta na chegada, dá desconto, combina pagamentos, estorna e mostra o recibo", async ({ page, request }) => {
  const appointmentId = await prepare(request);
  await page.goto(`/entrar?voltar=/agenda/${appointmentId}`);
  await signIn(page, admin.email, admin.password);
  await page.getByRole("button", { name: "Registrar chegada" }).click();
  await page.getByRole("link", { name: "Receber pagamento" }).click();

  const dialog = page.getByRole("dialog");
  await page.getByRole("button", { name: "Dar desconto" }).click();
  await dialog.getByLabel(`Drenagem ${run}`).fill("20");
  await dialog.getByRole("button", { name: "Salvar desconto" }).click();
  await expect(dialog.getByRole("alert")).toHaveText("Informe o motivo do desconto.");
  await dialog.getByLabel("Motivo").fill("Primeira visita");
  await dialog.getByRole("button", { name: "Salvar desconto" }).click();
  await expect(page.getByText("Motivo do desconto: Primeira visita")).toBeVisible();

  await page.getByRole("button", { name: "Registrar pagamento" }).click();
  await expect(dialog.getByLabel("Valor em reais")).toHaveValue("180,00");
  await dialog.getByRole("combobox", { name: "Forma de pagamento" }).click();
  await page.getByRole("option", { name: "Dinheiro" }).click();
  await dialog.getByLabel("Valor em reais").fill("80");
  await dialog.getByRole("button", { name: "Registrar" }).click();
  await expect(page.getByText("Paga em parte")).toBeVisible();

  await page.getByRole("button", { name: "Registrar pagamento" }).click();
  await expect(dialog.getByLabel("Valor em reais")).toHaveValue("100,00");
  await dialog.getByRole("combobox", { name: "Forma de pagamento" }).click();
  await page.getByRole("option", { name: "Cartão de crédito" }).click();
  await dialog.getByRole("combobox", { name: "Parcelas" }).click();
  await page.getByRole("option", { name: "3 vezes", exact: true }).click();
  await dialog.getByRole("button", { name: "Registrar" }).click();
  await expect(page.getByText("Paga", { exact: true })).toBeVisible();
  await expect(page.getByRole("button", { name: "Registrar pagamento" })).toHaveCount(0);

  await page.getByRole("button", { name: "Estornar Dinheiro" }).click();
  await dialog.getByLabel("Valor em reais").fill("30");
  await dialog.getByLabel("Motivo").fill("Troco errado");
  await dialog.getByRole("button", { name: "Estornar" }).click();
  await expect(page.getByText("Estorno: Troco errado")).toBeVisible();

  await page.getByRole("link", { name: "Recibo" }).click();
  await expect(page.getByText("Falta pagar R$ 30,00.")).toBeVisible();
  await page.getByRole("navigation", { name: "Principal" }).getByRole("link", { name: "Contas e pagamentos" }).click();
  await expect(page.getByRole("main").getByRole("link", { name: client })).toBeVisible();
});
