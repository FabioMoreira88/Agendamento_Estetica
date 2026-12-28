"use client";

import { listAppointments } from "@agendamento-estetica/api-client";
import { useQuery } from "@tanstack/react-query";
import { ChevronLeft, ChevronRight, Plus } from "lucide-react";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { Suspense } from "react";
import { AppointmentList } from "@/components/appointment-list";
import { LoadError, PageHeader, RequirePermission } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Skeleton } from "@/components/ui/skeleton";
import { can } from "@/lib/access";
import { bookingHref, parseDate, todayIn } from "@/lib/appointments";
import { formatLongDate } from "@/lib/format";
import { everyPage } from "@/lib/pages";
import { addDays } from "@/lib/schedule";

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
  const today = todayIn(unit?.timeZone);
  const date = parseDate(useSearchParams().get("dia")) ?? today;
  const show = (day: string) => router.replace(day === today ? "/agenda" : `/agenda?dia=${day}`);
  const appointments = useQuery({
    queryKey: ["appointments", "day", unit?.id, date],
    queryFn: () =>
      everyPage((page) =>
        listAppointments({ query: { unitId: unit?.id, from: date, to: date, page, size: 100 }, throwOnError: true }),
      ),
    // Outras pessoas também marcam horários.
    refetchInterval: 60_000,
  });

  return (
    <>
      <PageHeader title="Agenda" description={formatLongDate(date)}>
        {can(profile, "appointment:manage") && (
          <Button asChild>
            <Link href={bookingHref({ startsAt: date < today ? undefined : date })}>
              <Plus /> Novo agendamento
            </Link>
          </Button>
        )}
      </PageHeader>
      <div className="mb-4 flex flex-wrap items-center gap-2">
        <Button variant="outline" size="icon" aria-label="Dia anterior" onClick={() => show(addDays(date, -1))}>
          <ChevronLeft />
        </Button>
        <Input
          type="date"
          aria-label="Dia"
          className="w-40 bg-background"
          value={date}
          onChange={(event) => event.target.value && show(event.target.value)}
        />
        <Button variant="outline" size="icon" aria-label="Próximo dia" onClick={() => show(addDays(date, 1))}>
          <ChevronRight />
        </Button>
        {date !== today && (
          <Button variant="outline" onClick={() => show(today)}>
            Hoje
          </Button>
        )}
      </div>
      {appointments.isError ? (
        <LoadError error={appointments.error} onRetry={() => appointments.refetch()} />
      ) : !appointments.data ? (
        <Skeleton className="h-64 w-full" />
      ) : appointments.data.length === 0 ? (
        <p className="rounded-lg border bg-card p-6 text-muted-foreground">Nenhum atendimento marcado neste dia.</p>
      ) : (
        <AppointmentList appointments={appointments.data} showUnit={!unit && profile.units.length > 1} />
      )}
    </>
  );
}
