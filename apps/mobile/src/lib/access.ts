import type { Profile } from "@agendamento-estetica/api-client";

/** Só decide o que mostrar. Quem protege os dados é a API, que confere cada chamada. */
export function canInUnit(profile: Profile | undefined, permissions: string[], unitId?: string): boolean {
  return !!profile?.access.some(
    (grant) =>
      grant.permissions.some((code) => permissions.includes(code)) &&
      (!unitId || !grant.unitId || grant.unitId === unitId),
  );
}

export const COMMISSIONS = ["commission:own", "commission:manage"];
export const HEALTH_RECORD = ["health-record:own", "health-record:manage"];
export const BLOCKS = ["schedule-block:own", "schedule-block:manage"];
