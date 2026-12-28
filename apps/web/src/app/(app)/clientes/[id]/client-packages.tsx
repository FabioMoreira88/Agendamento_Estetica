"use client";

import { listClientPackages } from "@agendamento-estetica/api-client";
import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { Plus } from "lucide-react";
import { useState } from "react";
import { PackageList } from "@/components/package-list";
import { LoadError, Pagination } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { SellDialog } from "../../pacotes/sell-dialog";

export function ClientPackages({ clientId, active }: { clientId: string; active: boolean }) {
  const { profile } = useSession();
  const [page, setPage] = useState(0);
  const [selling, setSelling] = useState(false);
  const packages = useQuery({
    queryKey: ["packages", "client", clientId, page],
    queryFn: async () => (await listClientPackages({ query: { clientId, page, size: 5 }, throwOnError: true })).data,
    placeholderData: keepPreviousData,
  });

  return (
    <section aria-labelledby="pacotes" className="rounded-lg border bg-card p-6 lg:col-span-2">
      <div className="mb-4 flex items-center justify-between gap-4">
        <h2 id="pacotes" className="font-semibold">
          Pacotes
        </h2>
        {active && (
          <Button variant="outline" size="sm" onClick={() => setSelling(true)}>
            <Plus /> Vender pacote
          </Button>
        )}
      </div>
      {packages.isError ? (
        <LoadError error={packages.error} onRetry={() => packages.refetch()} />
      ) : !packages.data ? (
        <Skeleton className="h-24 w-full" />
      ) : packages.data.items.length === 0 ? (
        <p className="text-muted-foreground">Nenhum pacote.</p>
      ) : (
        <>
          <PackageList packages={packages.data.items} showClient={false} showUnit={profile.units.length > 1} />
          <Pagination {...packages.data} onChange={setPage} />
        </>
      )}
      {selling && <SellDialog clientId={clientId} onClose={() => setSelling(false)} />}
    </section>
  );
}
