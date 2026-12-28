import { expect, test, type APIRequestContext } from "@playwright/test";
import { admin, signIn } from "./sign-in";

const run = Date.now().toString(36);
const names = { unit: `Leste ${run}`, service: `Limpeza ${run}`, ana: `Ana ${run}`, clara: `Clara ${run}`, eva: `Eva ${run}` };

/** Amanhã em São Paulo, onde fica a unidade. */
const tomorrow = new Intl.DateTimeFormat("sv-SE", { dateStyle: "short", timeZone: "America/Sao_Paulo" }).format(
  Date.now() + 24 * 60 * 60 * 1000,
);

/** Os cadastros já têm os próprios testes, então aqui vão direto pela API. */
async function prepare(request: APIRequestContext) {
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
    return (await response.json()) as { id: string };
  };
  const unit = await send("POST", "/units", { name: names.unit, timeZone: "America/Sao_Paulo" });
  const category = await send("POST", "/service-categories", { name: `Rosto ${run}` });
  const service = await send("POST", "/services", {
    name: names.service,
    categoryId: category.id,
    durationMinutes: 60,
    bufferMinutes: 15,
    price: 120,
  });
  const ana = await send("POST", "/professionals", {
    bond: "EMPLOYEE",
    name: names.ana,
    unitIds: [unit.id],
    serviceIds: [service.id],
  });
  await send("PUT", `/professionals/${ana.id}/schedule`, {
    version: 0,
    unitId: unit.id,
    periods: ["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY"].map((day) => ({
      day,
      startsAt: "09:00",
      endsAt: "12:00",
    })),
  });
  await send("POST", "/clients", { name: names.eva, phone: `119${String(Date.now()).slice(-8)}` });
}

test("agenda, recusa horário ocupado, cancela e chama quem está na espera", async ({ page, request, context }) => {
  await prepare(request);
  const menu = page.getByRole("navigation", { name: "Principal" });
  await page.goto("/entrar?voltar=/agenda");
  await signIn(page, admin.email, admin.password);
  await page.getByRole("combobox", { name: "Unidade" }).click();
  await page.getByRole("option", { name: names.unit }).click();

  // A gerência decide o que o cliente marca sozinho.
  await page.getByRole("button", { name: "Marcação pelo aplicativo" }).click();
  await page.getByLabel("Agenda aberta").fill("30");
  await page.getByRole("button", { name: "Salvar" }).click();
  await expect(page.getByText("Marcação pelo aplicativo salva")).toBeVisible();

  // Cliente novo sem sair do agendamento.
  await page.getByRole("link", { name: "Novo agendamento" }).click();
  await page.getByRole("button", { name: "Novo cliente" }).click();
  const dialog = page.getByRole("dialog");
  await dialog.getByLabel("Nome", { exact: true }).fill(names.clara);
  await dialog.getByLabel("Telefone").fill(`119${String(Date.now()).slice(-8)}`);
  await dialog.getByRole("button", { name: "Cadastrar cliente" }).click();
  await expect(page.getByText(names.clara)).toBeVisible();
  await page.getByRole("combobox", { name: "Serviço 1" }).click();
  await page.getByRole("option", { name: names.service }).click();
  await page.getByLabel("Dia", { exact: true }).fill(tomorrow);
  await expect(page.getByRole("group", { name: "Manhã" }).getByRole("button")).toHaveCount(9);
  await page.getByRole("button", { name: "09:00" }).click();
  await expect(page.getByText(`${names.service} com ${names.ana}`)).toBeVisible();

  // Outra pessoa abre a mesma vaga antes de a primeira confirmar.
  const other = await context.newPage();
  await other.goto(`/agenda?dia=${tomorrow}`);
  await other.getByRole("link", { name: "Novo agendamento" }).click();
  await other.getByRole("searchbox", { name: "Cliente" }).fill(names.eva);
  await other.getByRole("button", { name: names.eva }).click();
  await other.getByRole("combobox", { name: "Serviço 1" }).click();
  await other.getByRole("option", { name: names.service }).click();
  await other.getByRole("button", { name: "09:00" }).click();

  await page.getByRole("button", { name: "Agendar", exact: true }).click();
  await expect(page.getByRole("heading", { name: names.clara })).toBeVisible();
  await expect(page.getByText("Pendente", { exact: true })).toBeVisible();
  await expect(page.getByText("Profissional responsável").locator("..")).toContainText(names.ana);
  await other.getByRole("button", { name: "Agendar", exact: true }).click();
  await expect(other.getByRole("alert").filter({ hasText: "está livre neste horário" }).or(
    other.getByRole("alert").filter({ hasText: "já tem atendimento neste horário" }),
  )).toBeVisible();
  await expect(other.getByRole("button", { name: "09:00" })).toHaveCount(0);
  await other.close();

  await menu.getByRole("link", { name: "Lista de espera" }).click();
  await page.getByRole("button", { name: "Adicionar cliente" }).click();
  await page.getByRole("searchbox", { name: "Cliente" }).fill(names.eva);
  await page.getByRole("button", { name: names.eva }).click();
  await page.getByRole("combobox", { name: "Serviço" }).click();
  await page.getByRole("option", { name: names.service }).click();
  await page.getByLabel("Até o dia").fill(tomorrow);
  await page.getByRole("button", { name: "Adicionar", exact: true }).click();
  await expect(page.getByText(`${names.service} com qualquer profissional`)).toBeVisible();

  // O calendário mostra o atendimento nas quatro visões.
  await page.goto(`/agenda?dia=${tomorrow}`);
  const booked = page.getByRole("main").getByRole("link", { name: names.clara });
  await expect(page.getByRole("region", { name: names.ana }).getByRole("link", { name: names.clara })).toBeVisible();
  for (const view of ["Semana", "Lista"]) {
    await page.getByRole("button", { name: view, exact: true }).click();
    await expect(booked).toBeVisible();
  }
  await page.getByRole("button", { name: "Mês", exact: true }).click();
  await page.getByRole("link", { name: "1 atendimento, 1 a confirmar" }).click();
  await page.getByRole("link", { name: `Agendar com ${names.ana} às 11:00` }).click();
  await expect(page.getByRole("combobox", { name: "Profissional 1" })).toHaveText(names.ana);
  await page.goBack();
  await booked.click();
  await page.getByRole("button", { name: "Confirmar" }).click();
  await expect(page.getByText("Confirmado", { exact: true }).first()).toBeVisible();
  await page.getByRole("link", { name: "Remarcar" }).click();
  await page.getByRole("button", { name: "10:00" }).click();
  await page.getByRole("button", { name: "Remarcar" }).click();
  await expect(page.getByText("10:00 às 11:00", { exact: false }).first()).toBeVisible();

  await page.getByRole("button", { name: "Cancelar agendamento" }).click();
  await page.getByRole("combobox", { name: "Quem cancelou" }).click();
  await page.getByRole("option", { name: "O cliente" }).click();
  await page.getByLabel("Motivo").fill("Imprevisto");
  await page.getByRole("dialog").getByRole("button", { name: "Cancelar agendamento" }).click();
  await expect(page.getByText("Cancelado pelo cliente: Imprevisto")).toBeVisible();

  await page.getByRole("link", { name: `Agendar ${names.eva}` }).click();
  await expect(page.getByRole("button", { name: "10:00" })).toHaveAttribute("aria-pressed", "true");
  await page.getByRole("button", { name: "Agendar", exact: true }).click();
  await expect(page.getByRole("heading", { name: names.eva })).toBeVisible();
  await menu.getByRole("link", { name: "Lista de espera" }).click();
  await expect(page.getByText("Ninguém esperando por uma vaga.")).toBeVisible();

  // Aviso ao bloquear um dia com atendimento.
  await menu.getByRole("link", { name: "Folgas e bloqueios" }).click();
  await page.getByRole("button", { name: "Novo bloqueio" }).click();
  await page.getByRole("combobox", { name: "Quem não atende" }).click();
  await page.getByRole("option", { name: "Unidade inteira" }).click();
  await page.getByLabel("Do dia").fill(tomorrow);
  await page.getByRole("button", { name: "Bloquear", exact: true }).click();
  await expect(page.getByText("1 agendamento atingido continua marcado", { exact: false })).toBeVisible();
});
