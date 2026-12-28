"use client";

import { listAppointments } from "@agendamento-estetica/api-client";
import { keepPreviousData, useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { useState } from "react";
import { AppointmentList } from "@/components/appointment-list";
import { LoadError, Pagination } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { can } from "@/lib/access";
import { bookingHref } from "@/lib/appointments";

export function ClientAppointments({ clientId, active }: { clientId: string; active: boolean }) {
  const { profile } = useSession();
  const [page, setPage] = useState(0);
  const appointments = useQuery({
    queryKey: ["appointments", "client", clientId, page],
    queryFn: async () =>
      (await listAppointments({ query: { clientId, newestFirst: true, page, size: 5 }, throwOnError: true })).data,
    placeholderData: keepPreviousData,
  });

  return (
    <section aria-labelledby="atendimentos" className="rounded-lg border bg-card p-6 lg:col-span-2">
      <div className="mb-4 flex items-center justify-between gap-4">
        <h2 id="atendimentos" className="font-semibold">
          Atendimentos
        </h2>
        {active && can(profile, "appointment:manage") && (
          <Button variant="outline" size="sm" asChild>
            <Link href={bookingHref({ clientId })}>Agendar</Link>
          </Button>
        )}
      </div>
      {appointments.isError ? (
        <LoadError error={appointments.error} onRetry={() => appointments.refetch()} />
      ) : !appointments.data ? (
        <Skeleton className="h-24 w-full" />
      ) : appointments.data.items.length === 0 ? (
        <p className="text-muted-foreground">Nenhum atendimento nas suas unidades.</p>
      ) : (
        <>
          <AppointmentList
            appointments={appointments.data.items}
            showDate
            showClient={false}
            showUnit={profile.units.length > 1}
          />
          <Pagination {...appointments.data} onChange={setPage} />
        </>
      )}
    </section>
  );
}
