import { client, logout, type TokenResponse } from "@agendamento-estetica/api-client";

/** O token de acesso fica só na memória. O de renovação fica em um cookie que o JavaScript não lê. */
let accessToken: string | undefined;
let refreshing: Promise<RefreshResult> | undefined;
let onEnded: () => void = () => {};

export type RefreshResult = "active" | "ended" | "unavailable";

const channel = typeof BroadcastChannel === "undefined" ? undefined : new BroadcastChannel("session");

export function startSession(token: string) {
  accessToken = token;
  channel?.postMessage("changed");
}

/** Avisa quando a sessão termina e recarrega se outra aba entrou ou saiu, para não misturar dois usuários. */
export function watchSession(ended: () => void) {
  onEnded = ended;
  const reload = () => window.location.reload();
  channel?.addEventListener("message", reload);
  return () => {
    onEnded = () => {};
    channel?.removeEventListener("message", reload);
  };
}

/** Chamadas simultâneas compartilham uma só renovação. */
export function refreshSession(): Promise<RefreshResult> {
  refreshing ??= requestRefresh().finally(() => {
    refreshing = undefined;
  });
  return refreshing;
}

async function requestRefresh(): Promise<RefreshResult> {
  try {
    const response = await fetch("/api/v1/auth/refresh", { method: "POST" });
    if (response.status === 401) {
      accessToken = undefined;
      return "ended";
    }
    if (!response.ok) return "unavailable";
    accessToken = ((await response.json()) as TokenResponse).accessToken;
    return "active";
  } catch {
    return "unavailable";
  }
}

export async function endSession() {
  await logout({ throwOnError: true });
  accessToken = undefined;
  channel?.postMessage("changed");
}

/** Quando o token de acesso vence, renova a sessão e repete a chamada uma vez. */
export async function authenticatedFetch(input: RequestInfo | URL, init?: RequestInit): Promise<Response> {
  const request = new Request(input, init);
  const retry = request.clone();
  const response = await fetch(request);
  const sent = request.headers.get("Authorization");
  if (response.status !== 401 || !sent) return response;

  // Outra chamada pode já ter renovado o token enquanto esta esperava.
  if (sent === `Bearer ${accessToken}`) {
    const result = await refreshSession();
    if (result === "ended") onEnded();
    if (result !== "active") return response;
  }
  if (!accessToken) return response;
  retry.headers.set("Authorization", `Bearer ${accessToken}`);
  return fetch(retry);
}

client.setConfig({ baseUrl: "", auth: () => accessToken, fetch: authenticatedFetch });
