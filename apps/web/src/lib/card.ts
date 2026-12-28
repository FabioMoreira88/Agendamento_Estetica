import type { CardReceivable } from "@agendamento-estetica/api-client";

/** Soma em centavos, para não acumular erro de arredondamento. A API refaz a conta ao conferir o depósito. */
export function sumNet(receivables: Pick<CardReceivable, "net">[]): number {
  return receivables.reduce((cents, { net }) => cents + Math.round(net * 100), 0) / 100;
}

/** Hoje, no fuso da unidade, no formato dos campos de data. */
export function todayIn(timeZone: string): string {
  return new Intl.DateTimeFormat("sv-SE", { dateStyle: "short", timeZone }).format(new Date());
}
