import type { Calendar } from "@agendamento-estetica/api-client";
import { DAYS, type Day } from "@/lib/labels";
import { addDays } from "@/lib/schedule";

export type CalendarView = "dia" | "semana" | "mes" | "lista";

export const VIEW_LABELS: Record<CalendarView, string> = { dia: "Dia", semana: "Semana", mes: "Mês", lista: "Lista" };

/** Minutos desde a meia-noite do dia da coluna. */
export type Span = { from: number; to: number };

export type Column = { date: string; professional: Calendar["professionals"][number] };

const DAY_MINUTES = 24 * 60;

/** Posição na semana, começando na segunda-feira. */
function weekIndex(date: string): number {
  return (new Date(`${date}T00:00:00Z`).getUTCDay() + 6) % 7;
}

export function dayOfWeek(date: string): Day {
  return DAYS[weekIndex(date)]!;
}

/** De segunda a domingo, na semana da data. */
export function weekOf(date: string): string[] {
  const monday = addDays(date, -weekIndex(date));
  return Array.from({ length: 7 }, (_, index) => addDays(monday, index));
}

/** Semanas inteiras que cobrem o mês da data. */
export function monthDays(date: string): string[] {
  const days = weekOf(`${date.slice(0, 8)}01`);
  while (days.at(-1)! < lastDayOfMonth(date)) days.push(...weekOf(addDays(days.at(-1)!, 1)));
  return days;
}

/** O mesmo dia em outro mês ou, se ele não existir, o último dia. */
export function addMonths(date: string, months: number): string {
  const first = new Date(`${date.slice(0, 8)}01T00:00:00Z`);
  first.setUTCMonth(first.getUTCMonth() + months);
  const month = first.toISOString().slice(0, 8);
  const last = lastDayOfMonth(`${month}01`);
  const day = `${month}${date.slice(8)}`;
  return day > last ? last : day;
}

function lastDayOfMonth(date: string): string {
  const next = new Date(`${date.slice(0, 8)}01T00:00:00Z`);
  next.setUTCMonth(next.getUTCMonth() + 1);
  return addDays(next.toISOString().slice(0, 10), -1);
}

export function toMinutes(time: string): number {
  const [hours = 0, minutes = 0] = time.split(":").map(Number);
  return hours * 60 + minutes;
}

export function toTime(minutes: number): string {
  return `${String(Math.floor(minutes / 60)).padStart(2, "0")}:${String(minutes % 60).padStart(2, "0")}`;
}

/** A parte de um período que cai no dia. */
export function spanInDay(period: { startsAt: string; endsAt: string }, date: string): Span | undefined {
  const [firstDay = "", start = ""] = period.startsAt.split("T");
  const [lastDay = "", end = ""] = period.endsAt.split("T");
  if (firstDay > date || lastDay < date) return undefined;
  const from = firstDay < date ? 0 : toMinutes(start);
  const to = lastDay > date ? DAY_MINUTES : toMinutes(end);
  return from < to ? { from, to } : undefined;
}

export function workSpans({ date, professional }: Column): Span[] {
  const day = dayOfWeek(date);
  return professional.workPeriods
    .filter((period) => period.day === day)
    .map(({ startsAt, endsAt }) => ({ from: toMinutes(startsAt), to: toMinutes(endsAt) }));
}

/** Horas cheias que mostram todo o trabalho e todos os atendimentos. */
export function visibleHours(spans: Span[]): Span {
  if (spans.length === 0) return { from: 8 * 60, to: 18 * 60 };
  const from = Math.min(...spans.map((span) => span.from));
  const to = Math.max(...spans.map((span) => span.to));
  return { from: Math.floor(from / 60) * 60, to: Math.ceil(to / 60) * 60 };
}

/** Inícios de meia em meia hora em que faz sentido tentar marcar. Quem confirma a vaga é a API. */
export function openStarts(work: Span[], taken: Span[], earliest: number): number[] {
  const starts: number[] = [];
  for (let start = 0; start < DAY_MINUTES; start += 30) {
    const working = work.some(({ from, to }) => from <= start && start < to);
    const free = taken.every(({ from, to }) => start + 30 <= from || to <= start);
    if (working && free && start >= earliest) starts.push(start);
  }
  return starts;
}
