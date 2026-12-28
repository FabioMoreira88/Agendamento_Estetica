import { expect, test } from "@playwright/test";
import { admin, signIn } from "./sign-in";

test("registra uma despesa que se repete, paga com juros, desfaz e cancela as próximas", async ({ page, request }) => {
  const run = Date.now().toString(36);
  const login = await request.post("/api/v1/auth/login", {
    data: { email: admin.email, password: admin.password, client: "WEB" },
  });
  const unit = await request.post("/api/v1/units", {
    data: { name: `Leste ${run}`, timeZone: "America/Sao_Paulo" },
    headers: { Authorization: `Bearer ${((await login.json()) as { accessToken: string }).accessToken}` },
  });
  expect(unit.ok(), await unit.text()).toBe(true);
  const dialog = page.getByRole("dialog");
  const choose = async (field: string, option: string) => {
    await dialog.getByRole("combobox", { name: field }).click();
    await page.getByRole("option", { name: option, exact: true }).click();
  };
  await page.goto("/entrar?voltar=/despesas/categorias");
  await signIn(page, admin.email, admin.password);
  await page.getByRole("button", { name: "Nova categoria" }).click();
  await dialog.getByLabel("Nome").fill(`Marketing ${run}`);
  await choose("Tipo", "Variável");
  await dialog.getByRole("button", { name: "Salvar categoria" }).click();
  await expect(page.getByText(`Marketing ${run}`)).toBeVisible();

  await page.goto("/despesas/fornecedores");
  await page.getByRole("button", { name: "Novo fornecedor" }).click();
  await dialog.getByLabel("Nome").fill(`Gráfica ${run}`);
  await dialog.getByRole("button", { name: "Salvar fornecedor" }).click();
  await page.getByLabel("Buscar por nome ou documento").fill(`grafica ${run}`);
  await expect(page.getByRole("button", { name: `Editar Gráfica ${run}` })).toBeVisible();

  await page.getByRole("link", { name: "Contas a pagar" }).first().click();
  await page.getByRole("button", { name: "Nova despesa" }).click();
  await dialog.getByLabel("Descrição").fill(`Panfletos ${run}`);
  await choose("Categoria", `Marketing ${run}`);
  await choose("Fornecedor", `Gráfica ${run}`);
  await dialog.getByLabel("Valor em reais").fill("1.200,50");
  await dialog.getByLabel("Quantos meses").fill("3");
  await choose("Unidade", `Leste ${run}`);
  await dialog.getByRole("button", { name: "Salvar despesa" }).click();
  await expect(page.getByText("Despesa registrada")).toBeVisible();

  await page.getByRole("combobox", { name: "Categoria" }).click();
  await page.getByRole("option", { name: `Marketing ${run}` }).click();
  const links = page.getByRole("link", { name: `Panfletos ${run}` });
  await expect(links).toHaveCount(3);
  await links.first().click();
  await expect(page.getByText("1 de 3", { exact: true })).toBeVisible();
  await page.getByRole("button", { name: "Pagar", exact: true }).click();
  await choose("Forma de pagamento", "Boleto");
  await dialog.getByLabel("Valor pago em reais").fill("1.210");
  await dialog.getByRole("button", { name: "Registrar pagamento" }).click();
  await expect(page.getByText("Com juros ou multa")).toBeVisible();

  await page.getByRole("button", { name: "Desfazer pagamento" }).click();
  await dialog.getByLabel("Motivo").fill("Paguei outra conta");
  await dialog.getByRole("button", { name: "Desfazer" }).click();
  await expect(page.getByText("Em aberto", { exact: true })).toBeVisible();
  await expect(page.getByText("Paguei outra conta")).toBeVisible();

  await page.getByRole("button", { name: "Cancelar conta" }).click();
  await dialog.getByLabel("Cancelar também as próximas, dos meses seguintes").check();
  await dialog.getByLabel("Motivo").fill("Contrato encerrado");
  await dialog.getByRole("button", { name: "Cancelar conta" }).click();
  await expect(page.getByText("Contrato encerrado")).toBeVisible();
  await page.getByRole("link", { name: "Contas a pagar" }).first().click();
  await page.getByRole("combobox", { name: "Situação" }).click();
  await page.getByRole("option", { name: "Cancelada" }).click();
  await expect(page.getByRole("link", { name: `Panfletos ${run}` })).toHaveCount(3);
});

test("informa o saldo inicial, prevê uma despesa e a vê nos indicadores", async ({ page, request }) => {
  const run = Date.now().toString(36);
  const login = await request.post("/api/v1/auth/login", {
    data: { email: admin.email, password: admin.password, client: "WEB" },
  });
  const headers = { Authorization: `Bearer ${((await login.json()) as { accessToken: string }).accessToken}` };
  const unit = await request.post("/api/v1/units", {
    data: { name: `Oeste ${run}`, timeZone: "America/Sao_Paulo" },
    headers,
  });
  const unitId = ((await unit.json()) as { id: string }).id;
  const categories = await request.get("/api/v1/expense-categories", { headers });
  const rent = ((await categories.json()) as { id: string; name: string }[]).find(({ name }) => name === "Aluguel");
  const today = new Intl.DateTimeFormat("sv-SE", { dateStyle: "short", timeZone: "America/Sao_Paulo" }).format();
  const payable = await request.post("/api/v1/payables", {
    data: { unitId, categoryId: rent?.id, description: "Aluguel", amount: 900, dueOn: today },
    headers,
  });
  expect(payable.ok(), await payable.text()).toBe(true);

  await page.goto("/entrar?voltar=/fluxo-de-caixa");
  await signIn(page, admin.email, admin.password);
  await page.getByRole("combobox", { name: "Unidade" }).click();
  await page.getByRole("option", { name: `Oeste ${run}` }).click();
  await expect(page.getByText("Não informado")).toBeVisible();
  await page.getByRole("button", { name: "Saldo inicial" }).click();
  const dialog = page.getByRole("dialog");
  await dialog.getByLabel("Saldo em reais").fill("-1.250,50");
  await dialog.getByRole("button", { name: "Salvar saldo" }).click();
  await page.getByRole("button", { name: "Próximos 30 dias" }).click();
  await expect(page.getByText("-R$ 1.250,50")).toBeVisible();
  await expect(page.getByText("Deve sair R$ 900,00")).toBeVisible();
  await expect(page.getByText("-R$ 2.150,50").first()).toBeVisible();

  await page.getByRole("navigation", { name: "Principal" }).getByRole("link", { name: "Indicadores" }).click();
  await expect(page.getByRole("row", { name: "Lucro operacional estimado" })).toContainText("-R$ 900,00");
});
