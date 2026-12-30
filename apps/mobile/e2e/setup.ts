import { randomUUID } from "node:crypto";
import { readFile } from "node:fs/promises";
import path from "node:path";
import { test as base, expect, type APIRequestContext } from "@playwright/test";

const APP = path.join(__dirname, "../dist-web");
const MAIL = process.env.E2E_MAIL_URL ?? "http://localhost:8025";
const TYPES: Record<string, string> = { ".html": "text/html", ".js": "text/javascript", ".ttf": "font/ttf", ".png": "image/png" };

/** Entrega os arquivos do aplicativo no endereço do sistema. Só as chamadas da API chegam ao servidor. */
export const test = base.extend({
  context: async ({ context }, run) => {
    await context.route(
      ({ pathname }) => !pathname.startsWith("/api/"),
      async (route) => {
        const { pathname } = new URL(route.request().url());
        const file = path.extname(pathname) ? decodeURIComponent(pathname) : "/index.html";
        const body = await readFile(path.join(APP, file)).catch(() => undefined);
        if (!body) return route.fulfill({ status: 404 });
        return route.fulfill({ body, contentType: TYPES[path.extname(file)] ?? "application/octet-stream" });
      },
    );
    await run(context);
  },
});

/** Um administrador conectado à API, para montar o cenário. */
export async function signInAsAdmin(request: APIRequestContext) {
  const call = async (method: string, url: string, data?: object, token?: string) => {
    const response = await request.fetch(`/api/v1${url}`, {
      method,
      data,
      headers: token ? { Authorization: `Bearer ${token}` } : {},
    });
    expect(response.ok(), `${method} ${url}: ${await response.text()}`).toBe(true);
    return response.json().catch(() => undefined);
  };
  const { accessToken } = await call("POST", "/auth/login", {
    email: process.env.ADMIN_EMAIL,
    password: process.env.ADMIN_PASSWORD,
    client: "MOBILE",
  });
  const send = (method: string, url: string, data?: object) => call(method, url, data, accessToken);
  /** Envia uma imagem, como o sistema web faz. */
  const upload = async (url: string, content: Buffer) => {
    const response = await request.put(`/api/v1${url}`, {
      multipart: { file: { name: "logo.png", mimeType: "image/png", buffer: content } },
      headers: { Authorization: `Bearer ${accessToken}` },
    });
    expect(response.ok(), await response.text()).toBe(true);
    return response.json();
  };
  return Object.assign(send, { upload });
}

export type Admin = Awaited<ReturnType<typeof signInAsAdmin>>;

/**
 * Uma unidade com um serviço e uma profissional que atende todos os dias.
 *
 * @param createUser cria o usuário da profissional nesta unidade, quando ela vai entrar no aplicativo
 */
export async function createUnit(admin: Admin, createUser?: (unitId: string) => Promise<string>) {
  const suffix = randomUUID().slice(0, 8);
  const names = { unit: `Unidade ${suffix}`, service: `Limpeza ${suffix}`, professional: `Ana ${suffix}` };
  const unit = await admin("POST", "/units", { name: names.unit, timeZone: "America/Sao_Paulo", phone: "1130001000" });
  const category = await admin("POST", "/service-categories", { name: `Rosto ${suffix}` });
  const service = await admin("POST", "/services", {
    name: names.service,
    categoryId: category.id,
    durationMinutes: 60,
    price: 150,
  });
  const professional = await admin("POST", "/professionals", {
    bond: "EMPLOYEE",
    name: names.professional,
    unitIds: [unit.id],
    serviceIds: [service.id],
    userId: await createUser?.(unit.id),
  });
  const days = ["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY"];
  await admin("PUT", `/professionals/${professional.id}/schedule`, {
    version: 0,
    unitId: unit.id,
    // Desde a meia-noite, para o teste poder atender hoje em qualquer hora em que rodar.
    periods: days.map((day) => ({ day, startsAt: "00:00", endsAt: "18:00" })),
  });
  return { ...names, unitId: unit.id, serviceId: service.id, professionalId: professional.id };
}

/** Uma pessoa da equipe com a senha já definida. Responde o id dela. */
export async function createStaff(
  admin: Admin,
  request: APIRequestContext,
  person: { name: string; email: string; password: string },
  role: { role: string; unitId: string },
): Promise<string> {
  const user = await admin("POST", "/users", { name: person.name, email: person.email, roles: [role] });
  const { token } = await admin("POST", `/users/${user.id}/access-link`);
  const response = await request.post("/api/v1/auth/password", { data: { token, password: person.password } });
  expect(response.ok()).toBe(true);
  return user.id;
}

/** O código da mensagem mais recente que chegou para o endereço. */
export async function readCode(request: APIRequestContext, email: string): Promise<string> {
  let code: string | undefined;
  await expect(async () => {
    const found = await request.get(`${MAIL}/api/v1/search?query=${encodeURIComponent(`to:${email}`)}`);
    const [latest] = (await found.json()).messages;
    const message = await (await request.get(`${MAIL}/api/v1/message/${latest.ID}`)).json();
    code = /\b\d{6}\b/.exec(message.Text)?.[0];
    expect(code).toBeDefined();
  }).toPass({ timeout: 15_000 });
  return code!;
}

export { expect };
