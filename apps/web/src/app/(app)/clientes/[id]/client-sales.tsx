"use client";

import { listSales } from "@agendamento-estetica/api-client";
import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { useState } from "react";
import { LoadError, Pagination } from "@/components/page";
import { SaleList } from "@/components/sale-list";
import { useSession } from "@/components/session-provider";
import { Skeleton } from "@/components/ui/skeleton";

export function ClientSales({ clientId }: { clientId: string }) {
  const { profile } = useSession();
  const [page, setPage] = useState(0);
  const sales = useQuery({
    queryKey: ["sales", "client", clientId, page],
    queryFn: async () => (await listSales({ query: { clientId, page, size: 5 }, throwOnError: true })).data,
    placeholderData: keepPreviousData,
  });

  return (
    <section aria-labelledby="contas" className="rounded-lg border bg-card p-6 lg:col-span-2">
      <h2 id="contas" className="mb-4 font-semibold">
        Contas e pagamentos
      </h2>
      {sales.isError ? (
        <LoadError error={sales.error} onRetry={() => sales.refetch()} />
      ) : !sales.data ? (
        <Skeleton className="h-24 w-full" />
      ) : sales.data.items.length === 0 ? (
        <p className="text-muted-foreground">Nenhuma conta nas suas unidades.</p>
      ) : (
        <>
          <SaleList sales={sales.data.items} showClient={false} showUnit={profile.units.length > 1} />
          <Pagination {...sales.data} onChange={setPage} />
        </>
      )}
    </section>
  );
}
