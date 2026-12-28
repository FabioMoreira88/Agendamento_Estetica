"use client";

import { listClientPackages } from "@agendamento-estetica/api-client";
import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { Plus } from "lucide-react";
import Link from "next/link";
import { useId, useState } from "react";
import { PackageList } from "@/components/package-list";
import { LoadError, PageHeader, Pagination, RequirePermission } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { Button } from "@/components/ui/button";
import { Label } from "@/components/ui/label";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { Skeleton } from "@/components/ui/skeleton";
import { PACKAGE_STATUS_LABELS, type PackageStatus } from "@/lib/labels";
import { usePage } from "@/lib/use-page";
import { SellDialog } from "./sell-dialog";

export default function PackagesPage() {
  return (
    <RequirePermission permission="package:sell">
      <Packages />
    </RequirePermission>
  );
}

const ALL = "ALL";

function Packages() {
  const { profile, unit } = useSession();
  const id = useId();
  const [selling, setSelling] = useState(false);
  const [status, setStatus] = useState("ACTIVE");
  const [page, setPage] = usePage(unit?.id);
  const query = { unitId: unit?.id, status: status === ALL ? undefined : (status as PackageStatus) };
  const packages = useQuery({
    queryKey: ["packages", "list", query, page],
    queryFn: async ({ signal }) =>
      (await listClientPackages({ query: { ...query, page, size: 20 }, signal, throwOnError: true })).data,
    placeholderData: keepPreviousData,
  });

  return (
    <>
      <PageHeader title="Pacotes" description="Os pacotes vendidos e as sessões que cada cliente ainda tem.">
        <div className="flex flex-wrap gap-2">
          <Button variant="outline" asChild>
            <Link href="/pacotes/modelos">Pacotes oferecidos</Link>
          </Button>
          <Button onClick={() => setSelling(true)}>
            <Plus /> Vender pacote
          </Button>
        </div>
      </PageHeader>
      <div className="mb-4">
        <Label htmlFor={id} className="mb-1.5">
          Situação
        </Label>
        <Select
          value={status}
          onValueChange={(value) => {
            setStatus(value);
            setPage(0);
          }}
        >
          <SelectTrigger id={id} className="bg-background">
            <SelectValue />
          </SelectTrigger>
          <SelectContent>
            <SelectItem value={ALL}>Todas</SelectItem>
            {Object.entries(PACKAGE_STATUS_LABELS).map(([value, label]) => (
              <SelectItem key={value} value={value}>
                {label}
              </SelectItem>
            ))}
          </SelectContent>
        </Select>
      </div>
      {packages.isError ? (
        <LoadError error={packages.error} onRetry={() => packages.refetch()} />
      ) : !packages.data ? (
        <Skeleton className="h-64 w-full" />
      ) : packages.data.items.length === 0 ? (
        <p className="rounded-lg border bg-card p-6 text-muted-foreground">Nenhum pacote nesta situação.</p>
      ) : (
        <div aria-busy={packages.isPlaceholderData}>
          <PackageList packages={packages.data.items} showUnit={!unit && profile.units.length > 1} />
          <Pagination {...packages.data} onChange={setPage} />
        </div>
      )}
      {selling && <SellDialog onClose={() => setSelling(false)} />}
    </>
  );
}
