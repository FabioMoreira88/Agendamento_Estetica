import type { Dashboard } from "@agendamento-estetica/api-client";
import type { Period } from "@/components/filters";
import { addDays, monthPeriod } from "@/lib/cash-flow";
import { formatMonth, formatPlainDate } from "@/lib/format";
import { shiftMonth } from "@/lib/payable";

export type Interval = Dashboard["revenue"]["interval"];
type Point = Dashboard["revenue"]["points"][number];

export function periodShortcuts(today: string): { label: string; period: Period }[] {
  return [
    { label: "Hoje", period: { from: today, to: today } },
    { label: "Últimos 7 dias", period: { from: addDays(today, -6), to: today } },
    { label: "Este mês", period: monthPeriod(today) },
    { label: "Mês passado", period: monthPeriod(`${shiftMonth(today, -1)}-01`) },
    { label: "Este ano", period: { from: `${today.slice(0, 4)}-01-01`, to: `${today.slice(0, 4)}-12-31` } },
  ];
}

/** Intervalos que cabem no gráfico sem virar um borrão. O primeiro é o que ele usa se a pessoa não escolher. */
export function intervalsFor({ from, to }: Period): Interval[] {
  const days = (Date.parse(to) - Date.parse(from)) / 86_400_000 + 1;
  if (days <= 31) return ["DAY", "WEEK", "MONTH"];
  if (days <= 92) return ["WEEK", "DAY", "MONTH"];
  return ["MONTH", "WEEK"];
}

/** Como "04/01", "04/01 a 10/01" ou "janeiro de 2027". */
export function pointLabel({ from, to }: Point, interval: Interval): string {
  if (interval === "MONTH") return formatMonth(from);
  const short = (date: string) => formatPlainDate(date).slice(0, 5);
  return from === to ? short(from) : `${short(from)} a ${short(to)}`;
}
