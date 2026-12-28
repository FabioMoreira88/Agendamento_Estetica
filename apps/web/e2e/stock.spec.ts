import { expect, test } from "@playwright/test";
import { admin, signIn } from "./sign-in";

test("cadastra um produto, recebe, usa em um atendimento, conta e registra uma perda", async ({ page, request }) => {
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
  await send("POST", "/units", { name: `Outra ${run}`, timeZone: "America/Sao_Paulo" });
  const unitId = await send("POST", "/units", { name: `Oeste ${run}`, timeZone: "America/Sao_Paulo" });
  const categoryId = await send("POST", "/service-categories", { name: `Corpo ${run}` });
  const serviceId = await send("POST", "/services", { name: `Massagem ${run}`, categoryId, durationMinutes: 30, price: 90 });
  const professionalId = await send("POST", "/professionals", {
    bond: "EMPLOYEE",
    name: `Caio ${run}`,
    unitIds: [unitId],
    serviceIds: [serviceId],
  });
  const days = ["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY"];
  await send("PUT", `/professionals/${professionalId}/schedule`, {
    version: 0,
    unitId,
    periods: days.map((day) => ({ day, startsAt: "00:00", endsAt: "23:59" })),
  });
  const clientId = await send("POST", "/clients", { name: `Nina ${run}`, phone: `119${String(Date.now()).slice(-8)}` });
  const today = new Intl.DateTimeFormat("sv-SE", { dateStyle: "short", timeZone: "America/Sao_Paulo" }).format();
  const appointmentId = await send("POST", "/appointments", {
    unitId,
    clientId,
    startsAt: `${today}T00:00`,
    items: [{ serviceId, professionalId }],
  });

  const dialog = page.getByRole("dialog");
  const choose = async (field: string, option: string) => {
    await dialog.getByRole("combobox", { name: field, exact: true }).click();
    await page.getByRole("option", { name: option }).click();
  };
  const product = `Óleo ${run}`;
  await page.goto("/entrar?voltar=/estoque/produtos");
  await signIn(page, admin.email, admin.password);
  await page.getByRole("button", { name: "Categorias" }).click();
  await dialog.getByLabel("Nova categoria").fill(`Óleos ${run}`);
  await dialog.getByRole("button", { name: "Adicionar" }).click();
  await expect(dialog.getByRole("listitem").filter({ hasText: `Óleos ${run}` })).toBeVisible();
  await page.keyboard.press("Escape");
  await page.getByRole("button", { name: "Novo produto" }).click();
  await dialog.getByLabel("Nome").fill(product);
  await choose("Categoria", `Óleos ${run}`);
  await choose("Medida", "Mililitro");
  await dialog.getByLabel("Pedir a validade em cada entrada").check();
  await dialog.getByRole("button", { name: "Salvar produto" }).click();
  await expect(page.getByRole("listitem").filter({ hasText: product })).toContainText("mililitro, com validade");

  await page.goto("/servicos");
  await page.getByLabel("Buscar por nome").fill(`Massagem ${run}`);
  await page.getByRole("button", { name: `Produtos usados em Massagem ${run}` }).click();
  await dialog.getByRole("button", { name: "Incluir produto" }).click();
  await choose("Produto", product);
  await dialog.getByLabel("Quantidade, em ml").fill("30,5");
  await dialog.getByRole("button", { name: "Salvar produtos" }).click();
  await expect(page.getByText("Produtos salvos")).toBeVisible();

  await page.goto("/estoque");
  await page.getByRole("combobox", { name: "Unidade", exact: true }).last().click();
  await page.getByRole("option", { name: `Oeste ${run}` }).click();
  await page.getByRole("button", { name: "Registrar entrada" }).click();
  await choose("Produto", product);
  await dialog.getByLabel("Quantidade, em ml").fill("1.000");
  await dialog.getByLabel("Valor pago por tudo, em reais").fill("200");
  await dialog.getByLabel("Validade").fill(`${Number(today.slice(0, 4)) + 2}-06-30`);
  await dialog.getByLabel("Lote (opcional)").fill("L7");
  await dialog.getByRole("button", { name: "Registrar entrada" }).click();
  await expect(page.getByRole("link", { name: product })).toContainText("1.000 ml");

  for (const [version, status] of ["IN_PROGRESS", "COMPLETED"].entries()) {
    await send("PUT", `/appointments/${appointmentId}/status`, { version, status });
  }
  await page.getByRole("link", { name: product }).click();
  await expect(page.getByRole("region", { name: "Saldo" })).toContainText("969,5 ml");
  await expect(page.getByRole("listitem").filter({ hasText: "Usado em atendimento" })).toContainText("-30,5 ml");

  await page.getByRole("button", { name: "Estoque mínimo" }).click();
  await dialog.getByLabel("Quantidade, em ml").fill("950");
  await dialog.getByRole("button", { name: "Salvar" }).click();
  await expect(page.getByRole("region", { name: "Saldo" })).toContainText("950 ml");
  await page.getByRole("button", { name: "Registrar saída" }).click();
  await dialog.getByLabel("Quantidade, em ml").fill("69,5");
  await dialog.getByLabel("Motivo").fill("Frasco quebrado");
  await dialog.getByRole("button", { name: "Registrar saída" }).click();
  await expect(page.getByText("Abaixo do mínimo")).toBeVisible();
  await expect(page.getByText("Frasco quebrado")).toBeVisible();

  await page.goto("/estoque/inventario");
  await page.getByRole("combobox", { name: "Unidade", exact: true }).last().click();
  await page.getByRole("option", { name: `Oeste ${run}` }).click();
  await page.getByRole("button", { name: "Registrar inventário" }).click();
  await expect(page.getByText("Digite a quantidade de pelo menos um produto.")).toBeVisible();
  await page.getByRole("textbox", { name: `Contado de ${product}` }).fill("880");
  await page.getByRole("button", { name: "Registrar inventário" }).click();
  await page.getByRole("link", { name: "Movimentações" }).click();
  await expect(page.getByRole("listitem").filter({ hasText: product }).filter({ hasText: "Inventário" })).toContainText(
    "Saldo: 880 ml",
  );
});
