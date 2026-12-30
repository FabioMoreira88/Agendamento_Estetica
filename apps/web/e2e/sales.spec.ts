import { expect, test, type APIRequestContext } from "@playwright/test";
import { openPage } from "./menu";
import { admin, signIn } from "./sign-in";

/** Cliente com atendimento hoje e outro daqui a três dias. Os cadastros já têm os próprios testes, então aqui vão direto pela API. */
async function prepare(request: APIRequestContext, run: string, { openCash = true } = {}) {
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
  if (openCash) await send("POST", "/cash-sessions", { unitId, openingAmount: 100 });
  const categoryId = await send("POST", "/service-categories", { name: `Corpo ${run}` });
  const serviceId = await send("POST", "/services", {
    name: `Drenagem ${run}`,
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
      startsAt: "00:00",
      endsAt: "23:59",
    })),
  });
  const clientId = await send("POST", "/clients", { name: `Clara ${run}`, phone: `119${String(Date.now()).slice(-8)}` });
  const book = (daysAhead: number) => {
    const day = new Intl.DateTimeFormat("sv-SE", { dateStyle: "short", timeZone: "America/Sao_Paulo" }).format(
      Date.now() + daysAhead * 24 * 60 * 60 * 1000,
    );
    return send("POST", "/appointments", {
      unitId,
      clientId,
      startsAt: `${day}T00:00`,
      items: [{ serviceId, professionalId }],
    });
  };
  return { clientId, today: await book(0), later: await book(3) };
}

test("abre a conta na chegada, dá desconto, combina pagamentos, estorna e mostra o recibo", async ({ page, request }) => {
  const run = Date.now().toString(36);
  const { today } = await prepare(request, run);
  await page.goto(`/entrar?voltar=/agenda/${today}`);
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
  await openPage(page, "Financeiro", "Contas e pagamentos");
  await expect(page.getByRole("main").getByRole("link", { name: `Clara ${run}` })).toBeVisible();
});

test("recebe o sinal, transforma em crédito no cancelamento, usa em outra conta e devolve o resto", async ({
  page,
  request,
}) => {
  const run = Date.now().toString(36);
  const { clientId, today, later } = await prepare(request, run);
  const dialog = page.getByRole("dialog");
  const choose = async (field: string, option: string) => {
    await dialog.getByRole("combobox", { name: field }).click();
    await page.getByRole("option", { name: option }).click();
  };
  await page.goto(`/entrar?voltar=/agenda/${later}`);
  await signIn(page, admin.email, admin.password);
  await page.getByRole("button", { name: "Receber sinal" }).click();
  await expect(dialog.getByText("pelo menos 24 horas de antecedência")).toBeVisible();
  await choose("Forma de pagamento", "Pix");
  await dialog.getByLabel("Valor em reais").fill("50");
  await dialog.getByRole("button", { name: "Registrar sinal" }).click();
  await expect(page.getByText("Guardado", { exact: true })).toBeVisible();

  await page.getByRole("button", { name: "Cancelar agendamento" }).click();
  await expect(dialog.getByText("vira crédito do cliente")).toBeVisible();
  await choose("Quem cancelou", "O cliente");
  await dialog.getByLabel("Motivo").fill("Viagem");
  await dialog.getByRole("button", { name: "Cancelar agendamento" }).click();
  await expect(page.getByText("Virou crédito", { exact: true })).toBeVisible();

  await page.goto(`/agenda/${today}`);
  await page.getByRole("button", { name: "Registrar chegada" }).click();
  await page.getByRole("link", { name: "Receber pagamento" }).click();
  await page.getByRole("button", { name: "Registrar pagamento" }).click();
  await choose("Forma de pagamento", "Crédito do cliente");
  await expect(dialog.getByLabel("Valor em reais")).toHaveValue("50,00");
  await dialog.getByLabel("Valor em reais").fill("30");
  await dialog.getByRole("button", { name: "Registrar" }).click();
  await expect(page.getByText("Paga em parte")).toBeVisible();

  await page.goto(`/clientes/${clientId}`);
  const credit = page.getByRole("region", { name: "Crédito" });
  await expect(credit.getByText("R$ 20,00", { exact: true })).toBeVisible();
  await credit.getByRole("button", { name: "Devolver" }).click();
  await choose("Unidade", `Norte ${run}`);
  await choose("Forma de devolução", "Pix");
  await dialog.getByLabel("Motivo").fill("Pediu de volta");
  await dialog.getByRole("button", { name: "Devolver" }).click();
  await expect(credit.getByText("R$ 0,00", { exact: true })).toBeVisible();
  await expect(credit.getByText("Devolvido ao cliente, Pix")).toBeVisible();
});

test("abre o caixa, recebe em dinheiro, faz sangria, fecha com diferença e justifica", async ({ page, request }) => {
  const run = Date.now().toString(36);
  const { today } = await prepare(request, run, { openCash: false });
  const dialog = page.getByRole("dialog");
  const payInCash = async () => {
    await page.getByRole("button", { name: "Registrar pagamento" }).click();
    await dialog.getByRole("combobox", { name: "Forma de pagamento" }).click();
    await page.getByRole("option", { name: "Dinheiro" }).click();
    await dialog.getByRole("button", { name: "Registrar" }).click();
  };
  await page.goto(`/entrar?voltar=/agenda/${today}`);
  await signIn(page, admin.email, admin.password);
  await page.getByRole("button", { name: "Registrar chegada" }).click();
  await page.getByRole("link", { name: "Receber pagamento" }).click();
  await payInCash();
  await expect(dialog.getByText("O caixa desta unidade está fechado")).toBeVisible();
  const sale = page.url();

  await page.goto("/caixa");
  await page.getByRole("button", { name: "Abrir caixa" }).click();
  await dialog.getByRole("combobox", { name: "Unidade" }).click();
  await page.getByRole("option", { name: `Norte ${run}` }).click();
  await dialog.getByLabel("Troco inicial em reais").fill("50");
  await dialog.getByRole("button", { name: "Abrir" }).click();
  await expect(page.getByRole("heading", { name: `Caixa de Norte ${run}` })).toBeVisible();
  const cash = page.url();

  await page.goto(sale);
  await payInCash();
  await expect(page.getByText("Paga", { exact: true })).toBeVisible();

  await page.goto(cash);
  await page.getByRole("button", { name: "Sangria" }).click();
  await dialog.getByLabel("Valor em reais").fill("100");
  await dialog.getByLabel("Motivo").fill("Depósito no banco");
  await dialog.getByRole("button", { name: "Registrar" }).click();
  await expect(page.getByText("Depósito no banco")).toBeVisible();
  await expect(page.getByText("Pagamento, Dinheiro")).toBeHidden();
  await page.getByRole("button", { name: "Fechar caixa" }).click();
  await dialog.getByLabel("Dinheiro contado em reais").fill("145");
  await dialog.getByRole("button", { name: "Fechar caixa" }).click();
  await expect(page.getByRole("region", { name: "Dinheiro" }).getByText("Faltaram R$ 5,00")).toBeVisible();
  await expect(page.getByText("Pagamento, Dinheiro")).toBeVisible();
  await page.getByRole("button", { name: "Justificar" }).click();
  await dialog.getByLabel("Justificativa").fill("Troco errado");
  await dialog.getByRole("button", { name: "Registrar" }).click();
  await expect(page.getByText("Troco errado")).toBeVisible();
  await expect(page.getByRole("button", { name: "Justificar" })).toBeHidden();
});

test("cadastra a taxa, gera as parcelas do cartão, confere com o extrato e desfaz", async ({ page, request }) => {
  const run = Date.now().toString(36);
  const { today } = await prepare(request, run);
  const dialog = page.getByRole("dialog");
  const choose = async (field: string, option: string) => {
    await dialog.getByRole("combobox", { name: field }).click();
    await page.getByRole("option", { name: option, exact: true }).click();
  };
  await page.goto("/entrar?voltar=/cartao");
  await signIn(page, admin.email, admin.password);
  await page.getByRole("button", { name: "Taxas e prazos" }).click();
  await choose("Unidade", `Norte ${run}`);
  await dialog.getByLabel("Taxa de Crédito em 2x, em %").fill("4,5");
  await dialog.getByRole("button", { name: "Salvar" }).click();
  await expect(page.getByText("Taxas salvas")).toBeVisible();

  await page.goto(`/agenda/${today}`);
  await page.getByRole("button", { name: "Registrar chegada" }).click();
  await page.getByRole("link", { name: "Receber pagamento" }).click();
  await page.getByRole("button", { name: "Registrar pagamento" }).click();
  await choose("Forma de pagamento", "Cartão de crédito");
  await choose("Parcelas", "2 vezes");
  await dialog.getByRole("button", { name: "Registrar" }).click();
  await expect(page.getByText("Paga", { exact: true })).toBeVisible();

  await page.goto("/cartao");
  await page.getByRole("combobox", { name: "Unidade" }).click();
  await page.getByRole("option", { name: `Norte ${run}` }).click();
  await expect(page.getByText("R$ 100,00 menos R$ 4,50 de taxa")).toHaveCount(2);
  await page.getByRole("checkbox").first().check();
  await expect(page.getByText("1 parcela, esperado R$ 95,50")).toBeVisible();
  await page.getByRole("button", { name: "Conferir depósito" }).click();
  await dialog.getByLabel("Valor no extrato em reais").fill("95");
  await dialog.getByRole("button", { name: "Conferir" }).click();
  await expect(dialog.getByText("Informe o motivo da diferença")).toBeVisible();
  await dialog.getByLabel("Motivo da diferença").fill("Aluguel da maquininha");
  await dialog.getByRole("button", { name: "Conferir" }).click();
  await expect(page.getByText("R$ 100,00 menos R$ 4,50 de taxa")).toHaveCount(1);

  await page.getByRole("link", { name: "Depósitos conferidos" }).click();
  await expect(page.getByText("Faltaram R$ 0,50")).toBeVisible();
  await page.getByRole("button", { name: "Desfazer" }).click();
  await dialog.getByLabel("Motivo").fill("Dia errado");
  await dialog.getByRole("button", { name: "Desfazer" }).click();
  await expect(page.getByText("Desfeito", { exact: true })).toBeVisible();
});

test("cadastra a regra de comissão, conclui o atendimento, paga o profissional e desfaz", async ({ page, request }) => {
  const run = Date.now().toString(36);
  const { today } = await prepare(request, run);
  const dialog = page.getByRole("dialog");
  await page.goto("/entrar?voltar=/comissoes/regras");
  await signIn(page, admin.email, admin.password);
  await page.getByRole("button", { name: "Nova regra" }).click();
  await dialog.getByRole("combobox", { name: "Profissional" }).click();
  await page.getByRole("option", { name: `Ana ${run}` }).click();
  await dialog.getByLabel("Comissão em %").fill("37,5");
  await dialog.getByRole("button", { name: "Salvar regra" }).click();
  await expect(page.getByText("Regra criada")).toBeVisible();

  await page.goto(`/agenda/${today}`);
  await page.getByRole("button", { name: "Registrar chegada" }).click();
  await page.getByRole("button", { name: "Concluir" }).click();
  await expect(page.getByText("Concluído", { exact: true }).first()).toBeVisible();

  await page.goto("/comissoes");
  await page.getByRole("combobox", { name: "Unidade" }).click();
  await page.getByRole("option", { name: `Norte ${run}` }).click();
  await expect(page.getByText("37,5% de R$ 200,00, regra por profissional")).toBeVisible();
  await page.getByRole("button", { name: `Pagar Ana ${run}` }).click();
  await expect(dialog.getByText("R$ 75,00 pelos atendimentos até")).toBeVisible();
  await dialog.getByRole("button", { name: "Registrar pagamento" }).click();
  await expect(page.getByText("Nada em aberto até este dia.")).toBeVisible();
  await expect(page.getByText("Acertada", { exact: true })).toBeVisible();

  await page.getByRole("link", { name: "Pagamentos feitos" }).click();
  await page.getByRole("link", { name: `Ana ${run}` }).click();
  await expect(page.getByText(`Drenagem ${run}`)).toBeVisible();
  await page.getByRole("button", { name: "Desfazer" }).click();
  await dialog.getByLabel("Motivo").fill("Valor errado");
  await dialog.getByRole("button", { name: "Desfazer" }).click();
  await expect(page.getByText("Valor errado")).toBeVisible();
  await page.goto("/comissoes");
  await expect(page.getByRole("button", { name: `Pagar Ana ${run}` })).toBeVisible();

  await openPage(page, "Administração", "Configurações");
  await page.getByRole("button", { name: "Desligar comissão" }).click();
  await expect(page.getByRole("alertdialog").getByText("a pagar, que continuam disponíveis")).toBeVisible();
  await page.getByRole("alertdialog").getByRole("button", { name: "Desligar comissão" }).click();
  await expect(page.getByText("Desligada", { exact: true })).toBeVisible();
  await page.getByRole("navigation", { name: "Principal" }).getByRole("button", { name: "Financeiro" }).click();
  await expect(page.getByRole("menuitem", { name: "Fluxo de caixa" })).toBeVisible();
  await expect(page.getByRole("menuitem", { name: "Comissões" })).toHaveCount(0);
  await page.keyboard.press("Escape");
  await page.getByRole("link", { name: "Ver comissões antigas" }).click();
  await expect(page.getByRole("button", { name: `Pagar Ana ${run}` })).toBeVisible();

  await openPage(page, "Administração", "Configurações");
  await page.getByRole("button", { name: "Ligar comissão" }).click();
  await expect(page.getByText("Ligada", { exact: true })).toBeVisible();
});
