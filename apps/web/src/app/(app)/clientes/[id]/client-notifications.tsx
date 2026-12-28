"use client";

import { listNotifications } from "@agendamento-estetica/api-client";
import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { useState } from "react";
import { NotificationList } from "@/components/notification-list";
import { LoadError, Pagination } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { Skeleton } from "@/components/ui/skeleton";

export function ClientNotifications({ clientId }: { clientId: string }) {
  const { profile } = useSession();
  const [page, setPage] = useState(0);
  const notifications = useQuery({
    queryKey: ["notifications", "client", clientId, page],
    queryFn: async () => (await listNotifications({ query: { clientId, page, size: 5 }, throwOnError: true })).data,
    placeholderData: keepPreviousData,
    staleTime: 0,
  });

  return (
    <section aria-labelledby="avisos" className="rounded-lg border bg-card p-6 lg:col-span-2">
      <h2 id="avisos" className="mb-4 font-semibold">
        Avisos
      </h2>
      {notifications.isError ? (
        <LoadError error={notifications.error} onRetry={() => notifications.refetch()} />
      ) : !notifications.data ? (
        <Skeleton className="h-24 w-full" />
      ) : notifications.data.items.length === 0 ? (
        <p className="text-muted-foreground">Nenhum aviso das suas unidades.</p>
      ) : (
        <>
          <NotificationList
            notifications={notifications.data.items}
            showClient={false}
            showUnit={profile.units.length > 1}
          />
          <Pagination {...notifications.data} onChange={setPage} />
        </>
      )}
    </section>
  );
}
