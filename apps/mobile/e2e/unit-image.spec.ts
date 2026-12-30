import { randomUUID } from "node:crypto";
import { createStaff, createUnit, expect, signInAsAdmin, test } from "./setup";

/** Um quadrado roxo de 2 pixels. */
const LOGO = Buffer.from(
  "iVBORw0KGgoAAAANSUhEUgAAAAIAAAACCAIAAAD91JpzAAAAFklEQVR4nGOs0opgYGBgYmBgYGBgAAAMHAEAsLKPZgAAAABJRU5ErkJggg==",
  "base64",
);

test("a imagem da unidade aparece no topo e no fundo do aplicativo", async ({ page, request }) => {
  const admin = await signInAsAdmin(request);
  const ana = { name: "Ana Lima", email: `ana-${randomUUID()}@teste.local`, password: "uma frase comprida" };
  const { unit, unitId } = await createUnit(admin, (id) =>
    createStaff(admin, request, ana, { role: "PROFESSIONAL", unitId: id }),
  );

  await page.goto("/");
  await page.getByLabel("E-mail").fill(ana.email);
  await page.getByLabel("Senha", { exact: true }).fill(ana.password);
  await page.getByRole("button", { name: "Entrar" }).click();
  await expect(page.getByText(/^Hoje, /)).toBeVisible();
  await expect(page.getByText(unit)).toHaveCount(0);

  const image = await admin.upload(`/unit-images?unitId=${unitId}`, LOGO);
  await page.goto("/");
  await expect(page.getByText(unit)).toBeVisible();
  await expect(page.locator(`img[src$="/unit-images/${image.id}"]`)).toHaveCount(2);
});
