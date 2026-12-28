import type { Calendar } from "@agendamento-estetica/api-client";
import Link from "next/link";
import { formatLongDate, formatShortDay, formatTime } from "@/lib/format";
import { STATUS_LABELS } from "@/lib/labels";
import { cn } from "@/lib/utils";
import { EVENT_STYLE } from "./event-style";

/** Semana da unidade inteira. Como há atendimentos ao mesmo tempo, cada dia é uma lista. */
export function WeekList({
  calendar,
  days,
  today,
  dayHref,
}: {
  calendar: Calendar;
  days: string[];
  today: string;
  dayHref: (date: string) => string;
}) {
  const names = new Map(calendar.professionals.map(({ id, name }) => [id, name]));
  return (
    <ol className="grid grid-cols-1 divide-y rounded-lg border bg-card lg:grid-cols-7 lg:divide-x lg:divide-y-0">
      {days.map((date) => {
        const events = calendar.events.filter((event) => event.startsAt.startsWith(date));
        return (
          <li key={date} className="min-w-0 p-2">
            <Link
              href={dayHref(date)}
              aria-label={formatLongDate(date)}
              className={cn(
                "block rounded-sm px-1 py-1 text-sm font-medium outline-none hover:underline focus-visible:ring-[3px] focus-visible:ring-ring/50 lg:text-center",
                date === today && "text-primary",
              )}
            >
              {formatShortDay(date)}
            </Link>
            <ul className="mt-1 grid gap-1">
              {events.map((event) => (
                <li key={`${event.appointmentId}-${event.startsAt}`} className="min-w-0">
                  <Link
                    href={`/agenda/${event.appointmentId}`}
                    title={`${event.serviceName}, ${STATUS_LABELS[event.status]}`}
                    className={cn(
                      "block rounded-sm border px-2 py-1 text-xs outline-none hover:brightness-95 focus-visible:ring-[3px] focus-visible:ring-ring/50",
                      EVENT_STYLE[event.status],
                    )}
                  >
                    <span className="block truncate">
                      <span className="tabular-nums">{formatTime(event.startsAt)}</span>{" "}
                      <span className="font-medium">{event.clientName}</span>
                    </span>
                    <span className="block truncate">{names.get(event.professionalId)}</span>
                    <span className="sr-only">{STATUS_LABELS[event.status]}</span>
                  </Link>
                </li>
              ))}
              {events.length === 0 && <li className="px-1 text-xs text-muted-foreground lg:text-center">Sem atendimentos</li>}
            </ul>
          </li>
        );
      })}
    </ol>
  );
}
