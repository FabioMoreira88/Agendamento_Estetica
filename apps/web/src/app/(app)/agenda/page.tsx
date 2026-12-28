"use client";

import { getCalendar, listAppointments, listCalendarDays, type UnitSummary } from "@agendamento-estetica/api-client";
import { useQuery } from "@tanstack/react-query";
import { ChevronLeft, ChevronRight, Plus } from "lucide-react";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { Suspense, useState } from "react";
import { AppointmentList } from "@/components/appointment-list";
import { LoadError, PageHeader, RequirePermission } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { Skeleton } from "@/components/ui/skeleton";
import { can, canInUnit } from "@/lib/access";
import { bookingHref, parseDate, todayIn } from "@/lib/appointments";
import { professionalsInUnitQuery } from "@/lib/booking";
import { addMonths, monthDays, VIEW_LABELS, weekOf, type CalendarView } from "@/lib/calendar";
import { formatLongDate, formatMonth, formatPlainDate, formatShortDay } from "@/lib/format";
import { everyPage } from "@/lib/pages";
import { addDays } from "@/lib/schedule";
import { MonthGrid } from "./month-grid";
import { OnlineBookingDialog } from "./online-booking-dialog";
import { RequestsBanner } from "./requests-banner";
import { TimeGrid } from "./time-grid";
import { WeekList } from "./week-list";

const EVERYONE = "todos";
/** Outras pessoas também marcam horários. */
const REFRESH = 60_000;

export default function AgendaPage() {
  return (
    <RequirePermission permission={["appointment:read", "appointment:own"]}>
      <Suspense>
        <Agenda />
      </Suspense>
    </RequirePermission>
  );
}

function Agenda() {
  const { profile, unit } = useSession();
  const router = useRouter();
  const params = useSearchParams();
  const today = todayIn(unit?.timeZone);
  const date = parseDate(params.get("dia")) ?? today;
  const asked = params.get("visao");
  const [settingUp, setSettingUp] = useState(false);
  // As colunas de tempo são de uma unidade só. Com todas elas, começa pela lista.
  const view: CalendarView = asked && asked in VIEW_LABELS ? (asked as CalendarView) : unit ? "dia" : "lista";
  const canFilter =
    !!unit && canInUnit(profile, "appointment:read", unit.id) && canInUnit(profile, "professional:read", unit.id);
  const professionals = useQuery({ ...professionalsInUnitQuery(unit?.id ?? ""), enabled: canFilter });
  const professionalId = professionals.data?.find(({ id }) => id === params.get("profissional"))?.id;

  const href = (change: { view?: CalendarView; date?: string; professionalId?: string }) => {
    const next = { view: asked ? view : undefined, date, professionalId, ...change };
    const query = new URLSearchParams();
    if (next.view) query.set("visao", next.view);
    if (next.date !== today) query.set("dia", next.date);
    if (next.professionalId) query.set("profissional", next.professionalId);
    return query.size === 0 ? "/agenda" : `/agenda?${query}`;
  };
  const step = (direction: 1 | -1) =>
    view === "mes" ? addMonths(date, direction) : addDays(date, direction * (view === "semana" ? 7 : 1));
  const week = weekOf(date);
  const period = {
    dia: formatLongDate(date),
    lista: formatLongDate(date),
    semana: `${formatPlainDate(week[0]!)} a ${formatPlainDate(week[6]!)}`,
    mes: formatMonth(date),
  }[view];
  const show = { date, professionalId, dayHref: (day: string) => href({ view: "dia", date: day }) };

  return (
    <>
      <PageHeader title="Agenda" description={period}>
        <div className="flex flex-wrap gap-2">
          {can(profile, "online-booking:manage") && (
            <Button variant="outline" onClick={() => setSettingUp(true)}>
              Marcação pelo aplicativo
            </Button>
          )}
          {can(profile, "appointment:manage") && (
            <Button asChild>
              <Link href={bookingHref({ professionalId, startsAt: date < today ? undefined : date })}>
                <Plus /> Novo agendamento
              </Link>
            </Button>
          )}
        </div>
      </PageHeader>
      {can(profile, "appointment:manage") && <RequestsBanner unitId={unit?.id} />}
      {settingUp && <OnlineBookingDialog onClose={() => setSettingUp(false)} />}
      <div className="mb-4 flex flex-wrap items-center gap-2">
        <Button variant="outline" size="icon" aria-label="Anterior" onClick={() => router.replace(href({ date: step(-1) }))}>
          <ChevronLeft />
        </Button>
        <Input
          type="date"
          aria-label="Dia"
          className="w-40 bg-background"
          value={date}
          onChange={(event) => event.target.value && router.replace(href({ date: event.target.value }))}
        />
        <Button variant="outline" size="icon" aria-label="Próximo" onClick={() => router.replace(href({ date: step(1) }))}>
          <ChevronRight />
        </Button>
        {date !== today && (
          <Button variant="outline" onClick={() => router.replace(href({ date: today }))}>
            Hoje
          </Button>
        )}
        {professionals.data && professionals.data.length > 1 && (
          <Select
            value={professionalId ?? EVERYONE}
            onValueChange={(id) => router.replace(href({ professionalId: id === EVERYONE ? undefined : id }))}
          >
            <SelectTrigger aria-label="Profissional" className="max-w-56 bg-background">
              <SelectValue />
            </SelectTrigger>
            <SelectContent>
              <SelectItem value={EVERYONE}>Todos os profissionais</SelectItem>
              {professionals.data.map(({ id, name }) => (
                <SelectItem key={id} value={id}>
                  {name}
                </SelectItem>
              ))}
            </SelectContent>
          </Select>
        )}
        <div role="group" aria-label="Visão" className="flex rounded-md border bg-background p-0.5 sm:ml-auto">
          {(Object.keys(VIEW_LABELS) as CalendarView[]).map((option) => (
            <Button
              key={option}
              size="sm"
              variant={option === view ? "secondary" : "ghost"}
              aria-pressed={option === view}
              onClick={() => router.replace(href({ view: option }))}
            >
              {VIEW_LABELS[option]}
            </Button>
          ))}
        </div>
      </div>
      {view === "lista" ? (
        <DayList date={date} professionalId={professionalId} />
      ) : !unit ? (
        <UnitChoice />
      ) : view === "mes" ? (
        <Month unit={unit} {...show} />
      ) : (
        <TimeView unit={unit} week={view === "semana" ? week : undefined} {...show} />
      )}
    </>
  );
}

type ViewProps = {
  unit: UnitSummary;
  date: string;
  professionalId: string | undefined;
  dayHref: (date: string) => string;
};

/** Um dia com uma coluna por profissional ou, com a semana, os sete dias. */
function TimeView({ unit, date, professionalId, dayHref, week }: ViewProps & { week?: string[] }) {
  const { profile } = useSession();
  const query = { unitId: unit.id, professionalId, from: week?.[0] ?? date, to: week?.[6] ?? date };
  const calendar = useQuery({
    queryKey: ["appointments", "calendar", query],
    queryFn: async () => (await getCalendar({ query, throwOnError: true })).data,
    refetchInterval: REFRESH,
  });
  if (calendar.isError) return <LoadError error={calendar.error} onRetry={() => calendar.refetch()} />;
  if (!calendar.data) return <Skeleton className="h-96 w-full" />;
  const { professionals } = calendar.data;
  if (professionals.length === 0) {
    return (
      <p className="rounded-lg border bg-card p-6 text-muted-foreground">Nenhum profissional ativo nesta unidade.</p>
    );
  }
  const [only, ...others] = professionals;
  if (week && (others.length > 0 || !only)) {
    return <WeekList calendar={calendar.data} days={week} today={todayIn(unit.timeZone)} dayHref={dayHref} />;
  }
  return (
    <TimeGrid
      calendar={calendar.data}
      columns={
        week && only
          ? week.map((day) => ({ date: day, professional: only }))
          : professionals.map((professional) => ({ date, professional }))
      }
      titleOf={(column) => (week ? formatShortDay(column.date) : column.professional.name)}
      canBook={canInUnit(profile, "appointment:manage", unit.id)}
    />
  );
}

function Month({ unit, date, professionalId, dayHref }: ViewProps) {
  const grid = monthDays(date);
  const query = { unitId: unit.id, professionalId, from: grid[0]!, to: grid.at(-1)! };
  const days = useQuery({
    queryKey: ["appointments", "days", query],
    queryFn: async () => (await listCalendarDays({ query, throwOnError: true })).data,
    refetchInterval: REFRESH,
  });
  if (days.isError) return <LoadError error={days.error} onRetry={() => days.refetch()} />;
  if (!days.data) return <Skeleton className="h-96 w-full" />;
  return <MonthGrid days={days.data} month={date.slice(0, 7)} today={todayIn(unit.timeZone)} dayHref={dayHref} />;
}

function DayList({ date, professionalId }: { date: string; professionalId: string | undefined }) {
  const { profile, unit } = useSession();
  const query = { unitId: unit?.id, professionalId, from: date, to: date };
  const appointments = useQuery({
    queryKey: ["appointments", "day", query],
    queryFn: () =>
      everyPage((page) => listAppointments({ query: { ...query, page, size: 100 }, throwOnError: true })),
    refetchInterval: REFRESH,
  });
  if (appointments.isError) return <LoadError error={appointments.error} onRetry={() => appointments.refetch()} />;
  if (!appointments.data) return <Skeleton className="h-64 w-full" />;
  if (appointments.data.length === 0) {
    return (
      <p className="rounded-lg border bg-card p-6 text-muted-foreground">Nenhum atendimento marcado neste dia.</p>
    );
  }
  return <AppointmentList appointments={appointments.data} showUnit={!unit && profile.units.length > 1} />;
}

function UnitChoice() {
  const { profile, selectUnit } = useSession();
  return (
    <div className="rounded-lg border bg-card p-6">
      <p className="mb-4">O calendário mostra uma unidade por vez. Escolha qual abrir.</p>
      <div className="flex flex-wrap gap-2">
        {profile.units
          .filter(({ active }) => active)
          .map(({ id, name }) => (
            <Button key={id} variant="outline" onClick={() => selectUnit(id)}>
              {name}
            </Button>
          ))}
      </div>
    </div>
  );
}
