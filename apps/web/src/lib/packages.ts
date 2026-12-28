import type { ClientPackageItem, PackageTemplateItem } from "@agendamento-estetica/api-client";

export function countSessions(sessions: number): string {
  return sessions === 1 ? "1 sessão" : `${sessions} sessões`;
}

/** Como "10 sessões de Limpeza de pele, 2 sessões de Massagem". */
export function describeTemplate(items: PackageTemplateItem[]): string {
  return items.map(({ service, sessions }) => `${countSessions(sessions)} de ${service.name}`).join(", ");
}

/** Como "Limpeza de pele: restam 3 de 10". */
export function describeRemaining({ description, remaining, sessions }: ClientPackageItem): string {
  if (remaining === 0) return `${description}: todas as sessões usadas`;
  return `${description}: ${remaining === 1 ? "resta" : "restam"} ${remaining} de ${sessions}`;
}
