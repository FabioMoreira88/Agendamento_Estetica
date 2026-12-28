"use client";

import { listSales } from "@agendamento-estetica/api-client";
import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { useId, useState } from "react";
import { LoadError, PageHeader, Pagination, RequirePermission } from "@/components/page";
import { SaleList } from "@/components/sale-list";
import { useSession } from "@/components/session-provider";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { Skeleton } from "@/components/ui/skeleton";
import { can } from "@/lib/access";
import { usePage } from "@/lib/use-page";
import { PolicyDialog } from "./policy-dialog";

const SETTLED: Record<string, boolean | undefined> = { receber: false, pagas: true, todas: undefined };

export default function SalesPage() {
  return (
    <RequirePermission permission="sale:read">
      <Sales />
    </RequirePermission>
  );
}

function Sales() {
  const { profile, unit } = useSession();
  const id = useId();
  const [filters, setFilters] = useState({ status: "receber", from: "", to: "" });
  const [editingPolicy, setEditingPolicy] = useState(false);
  const [page, setPage] = usePage(unit?.id);
  const change = (update: Partial<typeof filters>) => {
    setFilters({ ...filters, ...update });
    setPage(0);
  };
  const query = {
    unitId: unit?.id,
    settled: SETTLED[filters.status],
    from: filters.from || undefined,
    to: filters.to || undefined,
  };
  const sales = useQuery({
    queryKey: ["sales", query, page],
    queryFn: async ({ signal }) =>
      (await listSales({ query: { ...query, page, size: 20 }, signal, throwOnError: true })).data,
    placeholderData: keepPreviousData,
  });

  return (
    <>
      <PageHeader
        title="Contas e pagamentos"
        description="A conta de cada atendimento abre sozinha quando a chegada do cliente é registrada na agenda."
      >
        {can(profile, "deposit-policy:manage") && (
          <Button variant="outline" onClick={() => setEditingPolicy(true)}>
            Regra do sinal
          </Button>
        )}
      </PageHeader>
      <div className="mb-4 flex flex-wrap items-end gap-3">
        <div>
          <Label htmlFor={`${id}-status`} className="mb-1.5">
            Situação
          </Label>
          <Select value={filters.status} onValueChange={(status) => change({ status })}>
            <SelectTrigger id={`${id}-status`} className="bg-background">
              <SelectValue />
            </SelectTrigger>
            <SelectContent>
              <SelectItem value="receber">A receber</SelectItem>
              <SelectItem value="pagas">Pagas</SelectItem>
              <SelectItem value="todas">Todas</SelectItem>
            </SelectContent>
          </Select>
        </div>
        <div>
          <Label htmlFor={`${id}-from`} className="mb-1.5">
            De
          </Label>
          <Input
            id={`${id}-from`}
            type="date"
            className="bg-background"
            max={filters.to || undefined}
            value={filters.from}
            onChange={(event) => change({ from: event.target.value })}
          />
        </div>
        <div>
          <Label htmlFor={`${id}-to`} className="mb-1.5">
            Até
          </Label>
          <Input
            id={`${id}-to`}
            type="date"
            className="bg-background"
            min={filters.from || undefined}
            value={filters.to}
            onChange={(event) => change({ to: event.target.value })}
          />
        </div>
      </div>
      {sales.isError ? (
        <LoadError error={sales.error} onRetry={() => sales.refetch()} />
      ) : !sales.data ? (
        <Skeleton className="h-64 w-full" />
      ) : sales.data.items.length === 0 ? (
        <p className="rounded-lg border bg-card p-6 text-muted-foreground">Nenhuma conta com estes filtros.</p>
      ) : (
        <div aria-busy={sales.isPlaceholderData}>
          <SaleList sales={sales.data.items} showUnit={!unit && profile.units.length > 1} />
          <Pagination {...sales.data} onChange={setPage} />
        </div>
      )}
      {editingPolicy && <PolicyDialog onClose={() => setEditingPolicy(false)} />}
    </>
  );
}
