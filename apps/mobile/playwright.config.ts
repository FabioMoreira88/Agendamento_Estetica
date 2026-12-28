import { defineConfig, devices } from "@playwright/test";

/**
 * Roda a versão de navegador do aplicativo contra o sistema completo já no ar, com a caixa de e-mail de teste.
 * ADMIN_EMAIL e ADMIN_PASSWORD são os do primeiro administrador.
 */
export default defineConfig({
  testDir: "e2e",
  forbidOnly: !!process.env.CI,
  workers: 1,
  reporter: process.env.CI ? [["list"], ["html", { open: "never" }]] : "list",
  use: {
    baseURL: process.env.E2E_BASE_URL ?? "http://localhost:8000",
    locale: "pt-BR",
    screenshot: "only-on-failure",
  },
  projects: [{ name: "celular", use: devices["Pixel 7"] }],
});
