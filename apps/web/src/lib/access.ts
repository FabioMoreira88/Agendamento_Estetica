import type { Profile } from "@agendamento-estetica/api-client";

export type PermissionCode =
  | "user:read"
  | "user:manage"
  | "role:manage"
  | "unit:manage"
  | "audit:read"
  | "client:read"
  | "client:manage"
  | "consent-term:manage"
  | "catalog:read"
  | "catalog:manage"
  | "resource:manage"
  | "professional:read"
  | "professional:manage"
  | "schedule-block:manage"
  | "schedule-block:own"
  | "appointment:read"
  | "appointment:manage"
  | "appointment:own"
  | "online-booking:manage"
  | "health-record:manage"
  | "health-record:own"
  | "sale:read"
  | "sale:discount"
  | "payment:register"
  | "payment:refund"
  | "deposit-policy:manage"
  | "cash:operate"
  | "card:manage"
  | "commission:manage"
  | "commission:own"
  | "payable:manage"
  | "cash-flow:manage"
  | "package:sell"
  | "package:manage"
  | "stock:manage"
  | "report:read"
  | "notification:read"
  | "notification:manage";

/** Quem abre a ficha de saúde. O profissional só abre a de quem ele atende. */
export const HEALTH_RECORD: PermissionCode[] = ["health-record:manage", "health-record:own"];

/** O profissional só vê as próprias comissões. */
export const COMMISSIONS: PermissionCode[] = ["commission:manage", "commission:own"];

/** Só decide o que mostrar. Quem protege os dados é a API, que confere cada chamada. Com uma lista, basta uma das permissões. */
export function can(profile: Profile, permission: PermissionCode | PermissionCode[]): boolean {
  const accepted: string[] = [permission].flat();
  return profile.access.some((grant) => grant.permissions.some((code) => accepted.includes(code)));
}

export function canInUnit(profile: Profile, permission: PermissionCode, unitId: string): boolean {
  return profile.access.some(
    (grant) => grant.permissions.includes(permission) && (!grant.unitId || grant.unitId === unitId),
  );
}

/** Para o que é da empresa inteira, como os preços: ter a permissão em uma unidade só não basta. */
export function canEverywhere(profile: Profile, permission: PermissionCode): boolean {
  return profile.access.some((grant) => grant.permissions.includes(permission) && !grant.unitId);
}

export function isAdministrator(profile: Profile): boolean {
  return profile.access.some((grant) => grant.role === "ADMIN");
}

/** O perfil Cliente vale em todas as unidades, mas só conta quando o administrador deu permissões a ele. */
export function hasEveryUnit(profile: Profile): boolean {
  return profile.access.some((grant) => !grant.unitId && (grant.role !== "CLIENT" || grant.permissions.length > 0));
}

/** Aceita só caminhos deste site, para que um link malicioso não leve a pessoa para outro lugar após o login. */
export function safeReturnPath(path: string | null): string {
  if (!path?.startsWith("/")) return "/";
  const base = "https://interno.invalid";
  if (!URL.canParse(path, base)) return "/";
  const url = new URL(path, base);
  return url.origin === base ? url.pathname + url.search : "/";
}
