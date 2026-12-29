import type { Page } from "@playwright/test";

type Section = "Atendimento" | "Financeiro" | "Resultados" | "Serviços e equipe" | "Administração";

/** Abre uma página pelo menu lateral, como no computador. */
export async function openPage(page: Page, section: Section, name: string) {
  await page.getByRole("navigation", { name: "Principal" }).getByRole("button", { name: section }).click();
  await page.getByRole("menuitem", { name, exact: true }).click();
}
