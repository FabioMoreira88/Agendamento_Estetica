import { beforeEach, describe, expect, it, vi } from "vitest";

const API = "http://localhost/api/v1/users";
const status = (code: number, body: unknown = {}) => Response.json(body, { status: code });

/** Simula a API: aceita só o token atual e responde à renovação com o que o teste definir. */
function stubApi(refresh: () => Response | Promise<Response>) {
  const calls = { refresh: 0, bodies: [] as string[] };
  vi.stubGlobal("fetch", async (input: Request | string) => {
    if (typeof input === "string") {
      calls.refresh++;
      return refresh();
    }
    calls.bodies.push(await input.text());
    return status(input.headers.get("Authorization") === "Bearer novo" ? 200 : 401);
  });
  return calls;
}

describe("authenticatedFetch", () => {
  let session: typeof import("./session");
  const send = (init: RequestInit = {}) =>
    session.authenticatedFetch(API, { headers: { Authorization: "Bearer vencido" }, ...init });

  beforeEach(async () => {
    vi.resetModules();
    vi.stubGlobal("BroadcastChannel", undefined);
    session = await import("./session");
    session.startSession("vencido");
  });

  it("renova uma vez só e repete todas as chamadas com o corpo original", async () => {
    const calls = stubApi(() => status(200, { accessToken: "novo" }));
    const responses = await Promise.all([send({ method: "POST", body: "a" }), send({ method: "POST", body: "b" })]);
    expect(responses.map((response) => response.status)).toEqual([200, 200]);
    expect(calls.refresh).toBe(1);
    expect(calls.bodies.sort()).toEqual(["a", "a", "b", "b"]);
  });

  it("encerra a sessão quando a API recusa a renovação", async () => {
    stubApi(() => status(401));
    const ended = vi.fn();
    session.watchSession(ended);
    expect((await send()).status).toBe(401);
    expect(ended).toHaveBeenCalledOnce();
  });

  it("mantém a sessão quando a renovação falha por instabilidade", async () => {
    stubApi(() => Promise.reject(new TypeError("rede")));
    const ended = vi.fn();
    session.watchSession(ended);
    expect((await send()).status).toBe(401);
    expect(ended).not.toHaveBeenCalled();
  });

  it("não tenta renovar em chamadas sem token, como o login", async () => {
    const calls = stubApi(() => status(200, { accessToken: "novo" }));
    expect((await session.authenticatedFetch(API)).status).toBe(401);
    expect(calls.refresh).toBe(0);
  });
});
