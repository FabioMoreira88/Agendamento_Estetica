import type { Profile } from "@agendamento-estetica/api-client";

export type PermissionCode = "user:read" | "user:manage" | "role:manage" | "unit:manage" | "audit:read" | "client:read" | "client:manage" | "consent-term:manage";

/** Só decide o que mostrar. Quem protege os dados é a API, que confere cada chamada. */
export function can(profile: Profile, permission: PermissionCode): boolean {
  return profile.access.some((grant) => grant.permissions.includes(permission));
}

export function hasEveryUnit(profile: Profile): boolean {
  return profile.access.some((grant) => grant.role !== "CLIENT" && !grant.unitId);
}

/** Aceita só caminhos deste site, para que um link malicioso não leve a pessoa para outro lugar após o login. */
export function safeReturnPath(path: string | null): string {
  if (!path?.startsWith("/")) return "/";
  const base = "https://interno.invalid";
  if (!URL.canParse(path, base)) return "/";
  const url = new URL(path, base);
  return url.origin === base ? url.pathname + url.search : "/";
}
