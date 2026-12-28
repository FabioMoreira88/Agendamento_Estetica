"use client";

import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { AppointmentList } from "@/components/appointment-list";
import { BackLink } from "@/components/back-link";
import { LoadError, PageHeader, Pagination, RequirePermission } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { Skeleton } from "@/components/ui/skeleton";
import { todayIn } from "@/lib/appointments";
import { requestsQuery } from "@/lib/requests";
import { usePage } from "@/lib/use-page";

export default function RequestsPage() {
  return (
    <RequirePermission permission="appointment:manage">
      <Requests />
    </RequirePermission>
  );
}

function Requests() {
  const { profile, unit } = useSession();
  const [page, setPage] = usePage(unit?.id);
  const requests = useQuery({
    ...requestsQuery({ unitId: unit?.id, from: todayIn(unit?.timeZone) }, page, 20),
    placeholderData: keepPreviousData,
  });
  return (
    <>
      <BackLink href="/agenda">Agenda</BackLink>
      <PageHeader
        title="Pedidos do aplicativo"
        description="Cada horário fica guardado até você responder. Abra o pedido para confirmar, remarcar ou cancelar."
      />
      {requests.isError ? (
        <LoadError error={requests.error} onRetry={() => requests.refetch()} />
      ) : !requests.data ? (
        <Skeleton className="h-64 w-full" />
      ) : requests.data.items.length === 0 ? (
        <p className="rounded-lg border bg-card p-6 text-muted-foreground">Nenhum pedido esperando resposta.</p>
      ) : (
        <>
          <AppointmentList
            appointments={requests.data.items}
            showDate
            showUnit={!unit && profile.units.length > 1}
          />
          <Pagination {...requests.data} onChange={setPage} />
        </>
      )}
    </>
  );
}
