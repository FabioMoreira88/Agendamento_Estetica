import { expect, test } from "@playwright/test";
import { admin, signIn } from "./sign-in";

test("mostra o aviso de um horário marcado e deixa a unidade escolher o que avisar", async ({ page, request }) => {
  const run = Date.now().toString(36);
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
  const unit = `Avisos ${run}`;
  const unitId = await send("POST", "/units", { name: unit, timeZone: "America/Sao_Paulo" });
  const categoryId = await send("POST", "/service-categories", { name: `Rosto ${run}` });
  const serviceId = await send("POST", "/services", {
    name: `Peeling ${run}`,
    categoryId,
    durationMinutes: 30,
    price: 200,
  });
  const professionalId = await send("POST", "/professionals", {
    bond: "EMPLOYEE",
    name: `Ana ${run}`,
    unitIds: [unitId],
    serviceIds: [serviceId],
  });
  await send("PUT", `/professionals/${professionalId}/schedule`, {
    version: 0,
    unitId,
    periods: ["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY"].map((day) => ({
      day,
      startsAt: "08:00",
      endsAt: "20:00",
    })),
  });
  const client = `Clara ${run}`;
  const clientId = await send("POST", "/clients", { name: client, phone: `119${String(Date.now()).slice(-8)}` });
  const day = new Intl.DateTimeFormat("sv-SE", { dateStyle: "short", timeZone: "America/Sao_Paulo" }).format(
    Date.now() + 3 * 24 * 60 * 60 * 1000,
  );
  const book = (hour: string) =>
    send("POST", "/appointments", {
      unitId,
      clientId,
      startsAt: `${day}T${hour}:00`,
      items: [{ serviceId, professionalId }],
    });
  await book("14");

  await page.goto("/avisos");
  await signIn(page, admin.email, admin.password);
  const notices = page.getByRole("listitem").filter({ hasText: client });
  await expect(notices).toHaveCount(1);
  await expect(notices).toContainText("Horário marcado para");
  await expect(notices).toContainText("às 14:00");
  await expect(notices).toContainText("o envio estava desligado");
  await expect(notices).not.toContainText("Peeling");

  const configure = async () => {
    await page.getByRole("button", { name: "Configurar avisos" }).click();
    await page.getByRole("dialog").getByRole("combobox", { name: "Unidade" }).click();
    await page.getByRole("option", { name: unit }).click();
  };
  await configure();
  await page.getByRole("checkbox", { name: "Horário marcado" }).click();
  await page.getByLabel("Lembrar do horário").fill("48");
  await page.getByRole("button", { name: "Salvar" }).click();
  await expect(page.getByRole("dialog")).toBeHidden();
  await configure();
  await expect(page.getByRole("checkbox", { name: "Horário marcado" })).not.toBeChecked();
  await expect(page.getByLabel("Lembrar do horário")).toHaveValue("48");

  // Com o aviso desligado, um novo agendamento não cria outro.
  await book("16");
  await page.goto(`/clientes/${clientId}`);
  const section = page.getByRole("region", { name: "Avisos" });
  await expect(section.getByRole("listitem")).toHaveCount(1);
});
