import { expect, test } from "@playwright/test";
import { openPage } from "./menu";
import { admin, signIn } from "./sign-in";

const run = Date.now().toString().slice(-8);

test("cadastra um cliente, avisa sobre telefone repetido e registra um consentimento", async ({ page }) => {
  await page.goto("/entrar?voltar=/termos");
  await signIn(page, admin.email, admin.password);
  await page.getByRole("button", { name: /: Uso de imagem$/ }).click();
  await page.getByLabel("Texto do termo").fill(`Autorizo o uso da minha imagem. ${run}`);
  await page.getByRole("button", { name: /^Publicar versão/ }).click();
  await expect(page.getByText(`Autorizo o uso da minha imagem. ${run}`)).toBeVisible();

  await openPage(page, "Atendimento", "Clientes");
  await page.getByRole("button", { name: "Novo cliente" }).click();
  await page.getByLabel("Nome", { exact: true }).fill(`Lívia ${run}`);
  const phone = page.getByLabel("Telefone", { exact: true });
  await phone.pressSequentially(`119${run}`);
  await expect(phone).toHaveValue(`(11) 9${run.slice(0, 4)}-${run.slice(4)}`);
  await page.getByRole("button", { name: "Cadastrar cliente" }).click();
  await expect(page.getByRole("heading", { name: `Lívia ${run}` })).toBeVisible();

  await page.getByRole("button", { name: "Ler e registrar: Uso de imagem" }).click();
  await expect(page.getByRole("region", { name: "Texto do termo" })).toContainText(run);
  await page.getByRole("button", { name: "O cliente aceitou" }).click();
  await expect(page.getByText(/^Aceito em/)).toBeVisible();

  await page.getByRole("main").getByRole("link", { name: "Clientes" }).click();
  await page.getByRole("button", { name: "Novo cliente" }).click();
  await page.getByLabel("Nome", { exact: true }).fill(`Filha ${run}`);
  await page.getByLabel("WhatsApp", { exact: true }).fill(`119${run}`);
  await page.getByRole("button", { name: "Cadastrar cliente" }).click();
  await expect(page.getByText(`Este telefone já é de Lívia ${run}.`)).toBeVisible();
  await page.getByRole("button", { name: "Salvar mesmo assim" }).click();
  await expect(page.getByRole("heading", { name: `Filha ${run}` })).toBeVisible();

  await page.getByRole("main").getByRole("link", { name: "Clientes" }).click();
  await page.getByRole("searchbox").fill(`9${run}`);
  await expect(page.getByRole("row").filter({ hasText: run })).toHaveCount(2);
});

test("um e-mail repetido atualiza o cadastro que já existe", async ({ page }) => {
  await page.goto("/entrar?voltar=/clientes");
  await signIn(page, admin.email, admin.password);
  const open = async (name: string) => {
    await page.getByRole("button", { name: "Novo cliente" }).click();
    await page.getByLabel("Nome", { exact: true }).fill(name);
    await page.getByLabel("E-mail", { exact: true }).fill(`larissa${run}@teste.local`);
  };
  await open(`Larissa ${run}`);
  await page.getByLabel("Telefone", { exact: true }).fill("3899844189");
  await page.getByRole("button", { name: "Cadastrar cliente" }).click();
  await expect(page.getByLabel("Telefone", { exact: true })).toHaveAccessibleDescription(/todos os números/);
  await page.getByLabel("Telefone", { exact: true }).fill(`(38) 9${run.slice(0, 4)}-${run.slice(4)}`);
  await page.getByRole("button", { name: "Cadastrar cliente" }).click();
  await expect(page.getByRole("heading", { name: `Larissa ${run}` })).toBeVisible();

  await page.getByRole("main").getByRole("link", { name: "Clientes" }).click();
  await open(`Larissa Neves ${run}`);
  await page.getByRole("button", { name: "Cadastrar cliente" }).click();
  await expect(page.getByText(`Este e-mail já é de Larissa ${run}.`)).toBeVisible();
  await page.getByRole("button", { name: "Atualizar o cadastro" }).click();
  await expect(page.getByRole("heading", { name: `Larissa Neves ${run}` })).toBeVisible();

  await page.getByRole("main").getByRole("link", { name: "Clientes" }).click();
  await page.getByRole("searchbox").fill(`larissa${run}@`);
  await expect(page.getByRole("row").filter({ hasText: run })).toHaveCount(1);
});

test("o CEP preenche o endereço, e quem cadastra ainda pode corrigir", async ({ page }) => {
  // A consulta verdadeira depende de um serviço de fora, então aqui a resposta é combinada.
  await page.route("**/api/v1/postal-codes/*", (route) =>
    route.request().url().endsWith("/01001000")
      ? route.fulfill({ json: { street: "Praça da Sé", district: "Sé", city: "São Paulo", state: "SP" } })
      : route.fulfill({ status: 404, json: { code: "NOT_FOUND", detail: "CEP não encontrado." } }),
  );
  await page.goto("/entrar?voltar=/clientes");
  await signIn(page, admin.email, admin.password);
  await page.getByRole("button", { name: "Novo cliente" }).click();
  await page.getByLabel("Nome", { exact: true }).fill(`Marta ${run}`);
  await page.getByLabel("Número").fill("10");
  await page.getByLabel("CEP").fill("99999-999");
  await expect(page.getByLabel("CEP")).toHaveAccessibleDescription("CEP não encontrado.");
  await page.getByLabel("CEP").fill("01001-000");
  await expect(page.getByLabel("Rua")).toHaveValue("Praça da Sé");
  await expect(page.getByLabel("Cidade")).toHaveValue("São Paulo");
  await expect(page.getByLabel("Estado")).toHaveText("SP");
  await expect(page.getByLabel("Número")).toHaveValue("10");
  await expect(page.getByLabel("CEP")).toHaveAccessibleDescription("");
  await page.getByLabel("Bairro").fill("Centro");
  await page.getByRole("button", { name: "Cadastrar cliente" }).click();
  await expect(page.getByRole("heading", { name: `Marta ${run}` })).toBeVisible();
  await expect(page.getByText(/Praça da Sé.*10.*Centro.*São Paulo/)).toBeVisible();
});
