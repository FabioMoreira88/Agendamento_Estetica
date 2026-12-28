import { beforeEach, describe, expect, it, vi } from "vitest";

const API = "http://servidor/api/v1/me";
const stored: { token: string | null } = { token: null };

vi.mock("./server", () => ({ SERVER: "http://servidor" }));
vi.mock("./push", () => ({ forgetDevice: () => undefined }));
vi.mock("./token-storage", () => ({
  tokenStorage: {
    read: async () => stored.token,
    save: async (token: string) => void (stored.token = token),
    clear: async () => void (stored.token = null),
  },
}));

/** Simula a API: aceita só o token atual e responde à renovação com o que o teste definir. */
function stubApi(refresh: () => Response | Promise<Response>) {
  const calls = { refreshed: [] as string[], bodies: [] as (string | undefined)[] };
  vi.stubGlobal("fetch", async (url: string, init: RequestInit) => {
    if (url.endsWith("/refresh")) {
      calls.refreshed.push(JSON.parse(init.body as string).refreshToken);
      return refresh();
    }
    calls.bodies.push(init.body as string | undefined);
    const current = (init.headers as Record<string, string>).authorization === "Bearer novo";
    return Response.json({}, { status: current ? 200 : 401 });
  });
  return calls;
}

describe("sessão do aplicativo", () => {
  let session: typeof import("./session");
  const send = (init: RequestInit = {}) =>
    session.authenticatedFetch(API, { headers: { Authorization: "Bearer vencido" }, ...init });

  beforeEach(async () => {
    vi.resetModules();
    session = await import("./session");
    await session.startSession({ accessToken: "vencido", refreshToken: "r1", expiresIn: 900 });
  });

  it("renova uma vez só, guarda o token novo e repete as chamadas com o mesmo corpo", async () => {
    const calls = stubApi(() => Response.json({ accessToken: "novo", refreshToken: "r2" }));
    const responses = await Promise.all([send({ method: "POST", body: "a" }), send({ method: "POST", body: "b" })]);
    expect(responses.map(({ status }) => status)).toEqual([200, 200]);
    expect(calls.refreshed).toEqual(["r1"]);
    expect(calls.bodies.sort()).toEqual(["a", "a", "b", "b"]);
    expect(stored.token).toBe("r2");
  });

  it("mantém o token guardado quando a renovação não traz outro", async () => {
    stubApi(() => Response.json({ accessToken: "novo" }));
    expect((await send()).status).toBe(200);
    expect(stored.token).toBe("r1");
  });

  it("encerra a sessão quando a API recusa a renovação", async () => {
    stubApi(() => Response.json({}, { status: 401 }));
    const ended = vi.fn();
    session.watchSession(ended);
    expect((await send()).status).toBe(401);
    expect(ended).toHaveBeenCalledOnce();
    expect(stored.token).toBeNull();
  });

  it("continua conectado quando a internet cai", async () => {
    stubApi(() => Promise.reject(new TypeError("rede")));
    const ended = vi.fn();
    session.watchSession(ended);
    expect((await send()).status).toBe(401);
    expect(ended).not.toHaveBeenCalled();
    expect(stored.token).toBe("r1");
  });

  it("sai do aparelho mesmo sem internet", async () => {
    vi.stubGlobal("fetch", () => Promise.reject(new TypeError("rede")));
    await session.endSession();
    expect(stored.token).toBeNull();
    expect(await session.refreshSession()).toBe("ended");
  });
});
