import type { Calendar, CalendarEvent } from "@agendamento-estetica/api-client";
import Link from "next/link";
import { bookingHref, minutesNowIn, todayIn } from "@/lib/appointments";
import { openStarts, spanInDay, toTime, visibleHours, workSpans, type Column, type Span } from "@/lib/calendar";
import { formatTime } from "@/lib/format";
import { STATUS_LABELS } from "@/lib/labels";
import { cn } from "@/lib/utils";
import { EVENT_STYLE } from "./event-style";

const PIXELS_PER_MINUTE = 1.2;

/** Colunas de tempo, uma por profissional ou por dia. */
export function TimeGrid({
  calendar,
  columns,
  titleOf,
  canBook,
}: {
  calendar: Calendar;
  columns: Column[];
  titleOf: (column: Column) => string;
  canBook: boolean;
}) {
  const { timeZone } = calendar.unit;
  const today = todayIn(timeZone);
  const now = minutesNowIn(timeZone);
  const filled = columns.map((column) => {
    const { date, professional } = column;
    const events = calendar.events.flatMap((event) => {
      const span = event.professionalId === professional.id && spanInDay(event, date);
      return span ? [{ event, span }] : [];
    });
    const blocks = calendar.blocks.flatMap((block) => {
      const applies = !block.professionalId || block.professionalId === professional.id;
      return (applies && spanInDay(block, date)) || [];
    });
    return { column, work: workSpans(column), events, blocks };
  });
  const hours = visibleHours(filled.flatMap(({ work, events }) => [...work, ...events.map(({ span }) => span)]));
  const place = ({ from, to }: Span) => {
    const start = Math.max(from, hours.from);
    const end = Math.min(to, hours.to);
    return { top: (start - hours.from) * PIXELS_PER_MINUTE, height: Math.max(0, end - start) * PIXELS_PER_MINUTE };
  };
  const height = (hours.to - hours.from) * PIXELS_PER_MINUTE;
  const marks = Array.from({ length: (hours.to - hours.from) / 60 }, (_, index) => hours.from + index * 60);

  return (
    <div className="overflow-x-auto rounded-lg border bg-card">
      <div className="flex min-w-fit">
        <div className="sticky left-0 z-20 w-14 shrink-0 border-r bg-card">
          <div className="h-10 border-b" />
          <div className="relative" style={{ height }}>
            {marks.map((mark) => (
              <span
                key={mark}
                className="absolute right-2 text-xs text-muted-foreground tabular-nums"
                style={{ top: (mark - hours.from) * PIXELS_PER_MINUTE + 2 }}
              >
                {toTime(mark)}
              </span>
            ))}
          </div>
        </div>
        {filled.map(({ column, work, events, blocks }) => {
          const { date, professional } = column;
          const earliest = date < today ? Infinity : date === today ? now : 0;
          const taken = [...blocks, ...events.map(({ span }) => span)];
          return (
            <section
              key={`${date}-${professional.id}`}
              aria-label={titleOf(column)}
              className="min-w-36 flex-1 lg:min-w-28 border-r last:border-r-0"
            >
              <h2 className="flex h-10 items-center justify-center border-b px-2 text-sm font-medium">
                <span className={cn("truncate", date === today && "text-primary")}>{titleOf(column)}</span>
              </h2>
              <div className="relative bg-muted" style={{ height }}>
                {work.map((span) => (
                  <div key={span.from} className="absolute inset-x-0 bg-card" style={place(span)} />
                ))}
                {marks.slice(1).map((mark) => (
                  <div
                    key={mark}
                    className="absolute inset-x-0 border-t"
                    style={{ top: (mark - hours.from) * PIXELS_PER_MINUTE }}
                  />
                ))}
                {canBook &&
                  openStarts(work, taken, earliest).map((start) => (
                    // Atalho para o mouse e o toque. No teclado, o botão Novo agendamento evita dezenas de paradas.
                    <Link
                      key={start}
                      tabIndex={-1}
                      prefetch={false}
                      aria-label={`Agendar com ${professional.name} às ${toTime(start)}`}
                      href={bookingHref({
                        unitId: calendar.unit.id,
                        professionalId: professional.id,
                        startsAt: `${date}T${toTime(start)}`,
                      })}
                      className="absolute inset-x-0 px-2 text-xs text-transparent hover:bg-accent hover:text-accent-foreground"
                      style={place({ from: start, to: start + 30 })}
                    >
                      {toTime(start)}
                    </Link>
                  ))}
                {blocks.map((span, index) => (
                  <div
                    key={index}
                    className="absolute inset-x-0 overflow-hidden border-y bg-[repeating-linear-gradient(135deg,var(--border)_0_4px,var(--muted)_4px_10px)] px-2 py-0.5 text-xs text-muted-foreground"
                    style={place(span)}
                  >
                    Bloqueado
                  </div>
                ))}
                {events.map(({ event, span }) => (
                  <EventBlock key={`${event.appointmentId}-${event.startsAt}`} event={event} style={place(span)} />
                ))}
                {date === today && now >= hours.from && now < hours.to && (
                  <div
                    aria-hidden
                    className="pointer-events-none absolute inset-x-0 z-10 border-t-2 border-destructive"
                    style={{ top: (now - hours.from) * PIXELS_PER_MINUTE }}
                  />
                )}
              </div>
            </section>
          );
        })}
      </div>
    </div>
  );
}

function EventBlock({ event, style }: { event: CalendarEvent; style: { top: number; height: number } }) {
  const time = `${formatTime(event.startsAt)} às ${formatTime(event.endsAt)}`;
  const label = `${time}, ${event.clientName}, ${event.serviceName}, ${STATUS_LABELS[event.status]}`;
  return (
    <Link
      href={`/agenda/${event.appointmentId}`}
      aria-label={label}
      title={label}
      className={cn(
        "absolute inset-x-0.5 overflow-hidden rounded-sm border px-1.5 text-xs leading-4 outline-none hover:brightness-95 focus-visible:z-10 focus-visible:ring-[3px] focus-visible:ring-ring/50",
        EVENT_STYLE[event.status],
      )}
      style={style}
    >
      <span className="block truncate">
        <span className="tabular-nums">{formatTime(event.startsAt)}</span>{" "}
        <span className="font-medium">{event.clientName}</span>
      </span>
      <span className="block truncate">{event.serviceName}</span>
    </Link>
  );
}
