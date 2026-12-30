import { expect, test } from "@playwright/test";
import { LOGO } from "./logo";
import { openPage } from "./menu";
import { admin, signIn } from "./sign-in";

const run = Date.now().toString(36);

test("quem não entrou vai para o login e volta para a página pedida", async ({ page }) => {
  await page.goto("/usuarios");
  await expect(page).toHaveURL("/entrar?voltar=%2Fusuarios");

  await signIn(page, admin.email, "senha errada mesmo");
  await expect(page.getByRole("alert").filter({ hasText: /\S/ })).toBeVisible();

  await signIn(page, admin.email, admin.password);
  await expect(page.getByRole("heading", { name: "Usuários" })).toBeVisible();

  // Recarregar usa o cookie de renovação, já que o token de acesso fica só na memória.
  await page.reload();
  await expect(page.getByRole("heading", { name: "Usuários" })).toBeVisible();

  // O tema escolhido continua depois de recarregar.
  await page.getByRole("banner").getByRole("button").last().click();
  await page.getByRole("menuitem", { name: "Usar tema escuro" }).click();
  await page.reload();
  await expect(page.locator("html")).toHaveClass("dark");
  await page.getByRole("banner").getByRole("button").last().click();
  await page.getByRole("menuitem", { name: "Usar tema claro" }).click();
  await expect(page.locator("html")).not.toHaveClass("dark");

  await page.getByRole("banner").getByRole("button").last().click();
  await page.getByRole("menuitem", { name: "Sair" }).click();
  await expect(page).toHaveURL("/entrar");
  await page.goto("/usuarios");
  await expect(page).toHaveURL("/entrar?voltar=%2Fusuarios");
});

test("administrador convida uma recepcionista, que define a senha e entra", async ({ page, browser }) => {
  const unit = `Unidade ${run}`;
  const person = { name: `Rita ${run}`, email: `rita.${run}@teste.local`, password: "uma frase bem comprida" };

  await page.goto("/entrar");
  await signIn(page, admin.email, admin.password);
  await openPage(page, "Administração", "Unidades");
  await page.getByRole("button", { name: "Nova unidade" }).click();
  await page.getByLabel("Nome", { exact: true }).fill(unit);
  await page.getByLabel("Arquivo da imagem de nova unidade").setInputFiles(LOGO);
  await expect(page.getByRole("img", { name: "Imagem de nova unidade" })).toBeVisible();
  await expect(page.getByRole("radio", { name: "Roxo" })).toBeChecked();
  await page.getByText("Azul", { exact: true }).click();
  await page.getByRole("button", { name: "Criar unidade" }).click();
  await expect(page.getByRole("cell", { name: unit, exact: true })).toBeVisible();

  await openPage(page, "Administração", "Usuários");
  await page.getByRole("button", { name: "Convidar usuário" }).click();
  await page.getByLabel("Nome", { exact: true }).fill(person.name);
  await page.getByLabel("E-mail", { exact: true }).fill(person.email);
  await page.getByRole("combobox", { name: "Perfil 1", exact: true }).click();
  await page.getByRole("option", { name: "Recepcionista" }).click();
  await page.getByRole("combobox", { name: "Unidade do perfil 1" }).click();
  await page.getByRole("option", { name: unit }).click();
  await page.getByRole("button", { name: "Salvar e gerar link" }).click();
  await page.getByRole("button", { name: "Gerar link" }).click();
  const link = await page.getByRole("textbox", { name: "Link de acesso" }).inputValue();
  await page.getByRole("button", { name: "Concluir" }).click();
  await expect(page.getByRole("row", { name: person.name })).toContainText("Convite pendente");

  const context = await browser.newContext();
  const guest = await context.newPage();
  await guest.goto(link);
  await guest.getByLabel("Nova senha", { exact: true }).fill(person.password);
  await guest.getByLabel("Repita a nova senha").fill(person.password);
  await guest.getByRole("button", { name: "Salvar senha" }).click();
  await guest.getByRole("link", { name: "Entrar" }).click();
  await signIn(guest, person.email, person.password);
  await expect(guest.getByRole("heading", { name: "Olá, Rita" })).toBeVisible();
  await expect(guest.getByText(`Recepcionista em ${unit}`)).toBeVisible();
  // A imagem da unidade aparece para a equipe, e não para o administrador, mesmo com a unidade escolhida.
  const logo = guest.getByRole("banner").locator("img");
  await expect(logo).toBeVisible();
  expect(await logo.evaluate((image: HTMLImageElement) => image.naturalWidth)).toBeGreaterThan(0);
  await page.getByRole("combobox", { name: "Unidade" }).click();
  await page.getByRole("option", { name: unit }).click();
  await expect(page.getByRole("banner").locator("img")).toHaveCount(0);
  // Já a cor vale para quem está na unidade, inclusive o administrador.
  await expect(guest.locator("html")).toHaveAttribute("data-unit-color", "BLUE");
  await expect(page.locator("html")).toHaveAttribute("data-unit-color", "BLUE");
  await page.getByRole("combobox", { name: "Unidade" }).click();
  await page.getByRole("option", { name: "Todas as unidades" }).click();
  await expect(page.locator("html")).toHaveAttribute("data-unit-color", "PURPLE");
  await expect(guest.getByRole("navigation", { name: "Principal" }).getByRole("button")).toHaveText([
    "Atendimento",
    "Financeiro",
    "Serviços e equipe",
  ]);
  await expect(guest.getByRole("main").getByRole("link")).toHaveText([
    "Agenda",
    "Lista de espera",
    "Clientes",
    "Pacotes",
    "Avisos",
    "Contas e pagamentos",
    "Caixa",
    "Serviços",
    "Profissionais",
    "Folgas e bloqueios",
    "Salas e equipamentos",
  ]);
  // No celular, os atalhos ficam embaixo e o resto em Menu.
  await guest.setViewportSize({ width: 390, height: 844 });
  await expect(guest.getByRole("navigation", { name: "Principal" })).toHaveCount(0);
  await guest.getByRole("navigation", { name: "Atalhos" }).getByRole("link", { name: "Agenda" }).click();
  await expect(guest).toHaveURL("/agenda");
  await guest.getByRole("button", { name: "Menu", exact: true }).click();
  await guest.getByRole("button", { name: "Financeiro" }).click();
  await guest.getByRole("link", { name: "Caixa" }).click();
  await expect(guest).toHaveURL("/caixa");
  await guest.goto("/auditoria");
  await expect(guest.getByRole("heading", { name: "Sem acesso" })).toBeVisible();
  await context.close();

  await openPage(page, "Administração", "Auditoria");
  await expect(page.getByRole("row").filter({ hasText: `Criou o usuário ${person.name}` })).toBeVisible();
});
