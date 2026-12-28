import type { WorkPeriod, WorkPeriodRequest } from "@agendamento-estetica/api-client";
import { formatLocalDateTime, formatPlainDate } from "@/lib/format";
import { DAYS, type Day } from "@/lib/labels";

const MIDNIGHT = "00:00";

/** Só os dias com trabalho na unidade, na ordem da semana. */
export function workDays(schedule: WorkPeriod[], unitId: string): { day: Day; periods: WorkPeriod[] }[] {
  return DAYS.map((day) => ({
    day,
    periods: schedule.filter((period) => period.unitId === unitId && period.day === day),
  })).filter(({ periods }) => periods.length > 0);
}

/** Troca os horários dos dias escolhidos pelos de outro dia. */
export function copyDay(periods: WorkPeriodRequest[], from: Day, to: Day[]): WorkPeriodRequest[] {
  const source = periods.filter((period) => period.day === from);
  return [
    ...periods.filter((period) => !to.includes(period.day)),
    ...to.flatMap((day) => source.map((period) => ({ ...period, day }))),
  ];
}

/** O bloqueio de dias inteiros termina à meia-noite do dia seguinte ao último. */
export function blockPeriod(from: string, to: string, times?: { from: string; to: string }) {
  if (times) return { startsAt: `${from}T${times.from}`, endsAt: `${to}T${times.to}` };
  return { startsAt: `${from}T${MIDNIGHT}`, endsAt: `${addDays(to, 1)}T${MIDNIGHT}` };
}

export function formatBlock({ startsAt, endsAt }: { startsAt: string; endsAt: string }): string {
  const [firstDay = "", start = ""] = startsAt.split("T");
  const [lastDay = "", end = ""] = endsAt.split("T");
  if (start === MIDNIGHT && end === MIDNIGHT) {
    const last = addDays(lastDay, -1);
    return firstDay === last
      ? `${formatPlainDate(firstDay)}, dia inteiro`
      : `${formatPlainDate(firstDay)} a ${formatPlainDate(last)}`;
  }
  return firstDay === lastDay
    ? `${formatPlainDate(firstDay)}, ${start} às ${end}`
    : `${formatLocalDateTime(startsAt)} até ${formatLocalDateTime(endsAt)}`;
}

/** Avisa que a mudança não desmarcou ninguém. */
export function describeAffected(appointments: number): string {
  return appointments === 1
    ? "1 agendamento atingido continua marcado. Remarque ou cancele pela agenda."
    : `${appointments} agendamentos atingidos continuam marcados. Remarque ou cancele pela agenda.`;
}

/** A conta é feita em UTC, onde todo dia tem 24 horas. */
export function addDays(date: string, days: number): string {
  const instant = new Date(`${date}T00:00:00Z`);
  instant.setUTCDate(instant.getUTCDate() + days);
  return instant.toISOString().slice(0, 10);
}
