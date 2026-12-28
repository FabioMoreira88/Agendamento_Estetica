import { client, type TokenResponse } from "@agendamento-estetica/api-client";
import { forgetDevice } from "./push";
import { SERVER } from "./server";
import { tokenStorage } from "./token-storage";

/** O token de acesso fica só na memória. O de renovação fica no armazenamento seguro do aparelho. */
let accessToken: string | undefined;
let refreshing: Promise<RefreshResult> | undefined;
let onEnded: () => void = () => {};

export type RefreshResult = "active" | "ended" | "unavailable";

export function watchSession(ended: () => void) {
  onEnded = ended;
  return () => {
    onEnded = () => {};
  };
}

export async function startSession({ accessToken: token, refreshToken }: TokenResponse) {
  if (refreshToken) await tokenStorage.save(refreshToken);
  accessToken = token;
}

/** Chamadas simultâneas compartilham uma só renovação, porque cada token de renovação vale uma vez. */
export function refreshSession(): Promise<RefreshResult> {
  refreshing ??= requestRefresh().finally(() => {
    refreshing = undefined;
  });
  return refreshing;
}

async function requestRefresh(): Promise<RefreshResult> {
  try {
    const refreshToken = await tokenStorage.read();
    if (!refreshToken) return "ended";
    const response = await post("refresh", { refreshToken });
    if (response.status === 401) {
      await forget();
      return "ended";
    }
    if (!response.ok) return "unavailable";
    await startSession((await response.json()) as TokenResponse);
    return "active";
  } catch {
    return "unavailable";
  }
}

/** Sai do aparelho mesmo sem internet. Nesse caso, a sessão no servidor vence sozinha. */
export async function endSession() {
  const refreshToken = await tokenStorage.read();
  await forget();
  forgetDevice();
  if (refreshToken) await post("logout", { refreshToken }).catch(() => undefined);
}

async function forget() {
  accessToken = undefined;
  await tokenStorage.clear();
}

function post(action: "refresh" | "logout", body: object) {
  return fetch(`${SERVER}/api/v1/auth/${action}`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(body),
  });
}

/** Quando o token de acesso vence, renova a sessão e repete a chamada uma vez. */
export async function authenticatedFetch(input: RequestInfo | URL, init?: RequestInit): Promise<Response> {
  const request = new Request(input, init);
  const { method, url } = request;
  const headers: Record<string, string> = {};
  request.headers.forEach((value, name) => {
    headers[name] = value;
  });
  // O corpo é lido antes, porque uma requisição já enviada não pode ser repetida.
  const body = method === "GET" || method === "HEAD" ? undefined : (await request.text()) || undefined;
  const send = () => fetch(url, { method, headers, body, signal: init?.signal ?? request.signal, credentials: "omit" });

  const response = await send();
  const sent = headers.authorization;
  if (response.status !== 401 || !sent) return response;

  // Outra chamada pode já ter renovado o token enquanto esta esperava.
  if (sent === `Bearer ${accessToken}`) {
    const result = await refreshSession();
    if (result === "ended") onEnded();
    if (result !== "active") return response;
  }
  if (!accessToken) return response;
  headers.authorization = `Bearer ${accessToken}`;
  return send();
}

client.setConfig({ baseUrl: SERVER, auth: () => accessToken, fetch: authenticatedFetch });
