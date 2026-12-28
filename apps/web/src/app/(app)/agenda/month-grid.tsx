import type { CalendarDay } from "@agendamento-estetica/api-client";
import Link from "next/link";
import { formatLongDate } from "@/lib/format";
import { DAY_LABELS, DAYS } from "@/lib/labels";
import { cn } from "@/lib/utils";

function count(total: number, one: string, many: string): string {
  return `${total} ${total === 1 ? one : many}`;
}

/** Quantos atendimentos há em cada dia. Escolher um dia abre a agenda dele. */
export function MonthGrid({
  days,
  month,
  today,
  dayHref,
}: {
  days: CalendarDay[];
  /** Como 2027-01. */
  month: string;
  today: string;
  dayHref: (date: string) => string;
}) {
  return (
    <div className="overflow-hidden rounded-lg border bg-card">
      <div aria-hidden className="grid grid-cols-7 border-b text-center text-sm font-medium">
        {DAYS.map((day) => (
          <span key={day} className="py-2">
            {DAY_LABELS[day].slice(0, 3)}
          </span>
        ))}
      </div>
      <ol className="-mr-px -mb-px grid grid-cols-7">
        {days.map(({ date, appointments, pending, closed }) => {
          const summary = [
            appointments > 0 ? count(appointments, "atendimento", "atendimentos") : "Sem atendimentos",
            pending > 0 && `${pending} a confirmar`,
            closed && "Fechado",
          ].filter(Boolean);
          return (
            <li key={date} className="min-w-0 border-r border-b">
              <Link
                href={dayHref(date)}
                aria-label={[formatLongDate(date), ...summary].join(", ")}
                className={cn(
                  "flex h-20 flex-col gap-1 p-1.5 text-xs outline-none hover:bg-accent focus-visible:ring-[3px] focus-visible:ring-ring/50 focus-visible:ring-inset sm:h-24 sm:p-2",
                  !date.startsWith(month) && "bg-muted text-muted-foreground",
                )}
              >
                <span
                  className={cn(
                    "flex size-6 items-center justify-center rounded-full text-sm tabular-nums",
                    date === today && "bg-primary text-primary-foreground",
                  )}
                >
                  {Number(date.slice(8))}
                </span>
                {appointments > 0 && (
                  <span className="font-medium">
                    {appointments}
                    <span className="max-sm:hidden"> {appointments === 1 ? "atendimento" : "atendimentos"}</span>
                  </span>
                )}
                {pending > 0 && <span className="text-muted-foreground max-sm:hidden">{pending} a confirmar</span>}
                {closed && <span className="text-muted-foreground max-sm:-mx-1 max-sm:text-[0.625rem]">Fechado</span>}
              </Link>
            </li>
          );
        })}
      </ol>
    </div>
  );
}
