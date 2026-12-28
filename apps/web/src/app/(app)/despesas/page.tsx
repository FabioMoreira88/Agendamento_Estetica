"use client";

import {
  getPayablesSummary,
  listExpenseCategories,
  listPayables,
  listSuppliers,
  type Payable,
} from "@agendamento-estetica/api-client";
import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { Plus } from "lucide-react";
import Link from "next/link";
import { useId, useState } from "react";
import { LoadError, PageHeader, Pagination, RequirePermission } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { Skeleton } from "@/components/ui/skeleton";
import { formatMoney, formatPlainDate } from "@/lib/format";
import { PAYABLE_STATUS_LABELS, type PayableStatus } from "@/lib/labels";
import { everyPage } from "@/lib/pages";
import { usePage } from "@/lib/use-page";
import { PayDialog } from "./pay-dialog";
import { PayableDialog } from "./payable-dialog";
import { PayableStatusBadge } from "./payable-status-badge";

export default function PayablesPage() {
  return (
    <RequirePermission permission="payable:manage">
      <Payables />
    </RequirePermission>
  );
}

function Payables() {
  const [creating, setCreating] = useState(false);
  return (
    <>
      <PageHeader title="Contas a pagar" description="Registre as despesas e acompanhe os vencimentos.">
        <div className="flex flex-wrap gap-2">
          <Button variant="outline" asChild>
            <Link href="/despesas/fornecedores">Fornecedores</Link>
          </Button>
          <Button variant="outline" asChild>
            <Link href="/despesas/categorias">Categorias</Link>
          </Button>
          <Button onClick={() => setCreating(true)}>
            <Plus /> Nova despesa
          </Button>
        </div>
      </PageHeader>
      <Summary />
      <PayableList />
      {creating && <PayableDialog onClose={() => setCreating(false)} />}
    </>
  );
}

function Summary() {
  const { unit } = useSession();
  const summary = useQuery({
    queryKey: ["payables", "summary", unit?.id],
    queryFn: async () => (await getPayablesSummary({ query: { unitId: unit?.id }, throwOnError: true })).data,
  });
  if (summary.isError) {
    return (
      <div className="mb-6">
        <LoadError error={summary.error} onRetry={() => summary.refetch()} />
      </div>
    );
  }
  const totals = [
    { label: "Vencidas", value: summary.data?.overdue },
    { label: "Vencem em até 7 dias", value: summary.data?.nextSevenDays },
    { label: "Vencem em até 30 dias", value: summary.data?.nextThirtyDays },
  ];
  return (
    <dl className="mb-6 grid grid-cols-1 gap-3 sm:grid-cols-3">
      {totals.map(({ label, value }) => (
        <div key={label} className="rounded-lg border bg-card p-4">
          <dt className="text-sm text-muted-foreground">{label}</dt>
          <dd className="mt-1 text-xl font-semibold tabular-nums">
            {value === undefined ? <Skeleton className="h-7 w-28" /> : formatMoney(value)}
          </dd>
        </div>
      ))}
    </dl>
  );
}

const ALL = "ALL";

function PayableList() {
  const { profile, unit } = useSession();
  const id = useId();
  const [filters, setFilters] = useState({ status: "OPEN", categoryId: ALL, supplierId: ALL, from: "", to: "" });
  const [page, setPage] = usePage(unit?.id);
  const [paying, setPaying] = useState<Payable>();
  const change = (update: Partial<typeof filters>) => {
    setFilters({ ...filters, ...update });
    setPage(0);
  };
  const categories = useQuery({
    queryKey: ["payables", "categories"],
    queryFn: async () => (await listExpenseCategories({ throwOnError: true })).data,
  });
  const suppliers = useQuery({
    queryKey: ["payables", "suppliers", "names"],
    queryFn: () => everyPage((page) => listSuppliers({ query: { page, size: 100 }, throwOnError: true })),
  });
  const chosen = (value: string) => (value === ALL ? undefined : value);
  const query = {
    unitId: unit?.id,
    status: chosen(filters.status) as PayableStatus | undefined,
    categoryId: chosen(filters.categoryId),
    supplierId: chosen(filters.supplierId),
    from: filters.from || undefined,
    to: filters.to || undefined,
  };
  const payables = useQuery({
    queryKey: ["payables", "list", query, page],
    queryFn: async ({ signal }) =>
      (await listPayables({ query: { ...query, page, size: 20 }, signal, throwOnError: true })).data,
    placeholderData: keepPreviousData,
  });

  return (
    <>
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
              <SelectItem value={ALL}>Todas</SelectItem>
              {Object.entries(PAYABLE_STATUS_LABELS).map(([value, label]) => (
                <SelectItem key={value} value={value}>
                  {label}
                </SelectItem>
              ))}
            </SelectContent>
          </Select>
        </div>
        <div>
          <Label htmlFor={`${id}-categoryId`} className="mb-1.5">
            Categoria
          </Label>
          <Select value={filters.categoryId} onValueChange={(categoryId) => change({ categoryId })}>
            <SelectTrigger id={`${id}-categoryId`} className="max-w-64 bg-background">
              <SelectValue />
            </SelectTrigger>
            <SelectContent>
              <SelectItem value={ALL}>Todas</SelectItem>
              {categories.data?.map((item) => (
                <SelectItem key={item.id} value={item.id}>
                  {item.name}
                </SelectItem>
              ))}
            </SelectContent>
          </Select>
        </div>
        <div>
          <Label htmlFor={`${id}-supplierId`} className="mb-1.5">
            Fornecedor
          </Label>
          <Select value={filters.supplierId} onValueChange={(supplierId) => change({ supplierId })}>
            <SelectTrigger id={`${id}-supplierId`} className="max-w-64 bg-background">
              <SelectValue />
            </SelectTrigger>
            <SelectContent>
              <SelectItem value={ALL}>Todos</SelectItem>
              {suppliers.data?.map((item) => (
                <SelectItem key={item.id} value={item.id}>
                  {item.name}
                </SelectItem>
              ))}
            </SelectContent>
          </Select>
        </div>
        <div>
          <Label htmlFor={`${id}-from`} className="mb-1.5">
            Vence de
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
      {payables.isError ? (
        <LoadError error={payables.error} onRetry={() => payables.refetch()} />
      ) : !payables.data ? (
        <Skeleton className="h-64 w-full" />
      ) : payables.data.items.length === 0 ? (
        <p className="rounded-lg border bg-card p-6 text-muted-foreground">Nenhuma conta com estes filtros.</p>
      ) : (
        <div aria-busy={payables.isPlaceholderData}>
          <ul className="divide-y rounded-lg border bg-card">
            {payables.data.items.map((payable) => (
              <PayableRow
                key={payable.id}
                payable={payable}
                showUnit={!unit && profile.units.length > 1}
                onPay={() => setPaying(payable)}
              />
            ))}
          </ul>
          <Pagination {...payables.data} onChange={setPage} />
        </div>
      )}
      {paying && <PayDialog payable={paying} onClose={() => setPaying(undefined)} />}
    </>
  );
}

function PayableRow({ payable, showUnit, onPay }: { payable: Payable; showUnit: boolean; onPay: () => void }) {
  const paid = payable.payments.find(({ reversedAt }) => !reversedAt);
  return (
    <li className="flex flex-wrap items-center justify-between gap-x-6 gap-y-3 p-4">
      <div className="min-w-40 grow basis-0">
        <p className="flex flex-wrap items-center gap-2">
          <Link
            href={`/despesas/${payable.id}`}
            className="rounded-sm font-medium break-words underline-offset-4 outline-none hover:underline focus-visible:ring-[3px] focus-visible:ring-ring/50"
          >
            {payable.description}
          </Link>
          <PayableStatusBadge payable={payable} />
        </p>
        <p className="text-sm tabular-nums">
          {paid ? `Paga em ${formatPlainDate(paid.paidOn)}` : `Vencimento em ${formatPlainDate(payable.dueOn)}`}
          {payable.months > 1 && `, ${payable.position} de ${payable.months}`}
        </p>
        <p className="text-sm break-words text-muted-foreground">
          {[payable.category.name, payable.supplier?.name, showUnit && payable.unit.name].filter(Boolean).join(" · ")}
        </p>
      </div>
      <p className="font-medium tabular-nums">{formatMoney(paid?.amount ?? payable.amount)}</p>
      {payable.status === "OPEN" && (
        <Button size="sm" aria-label={`Pagar ${payable.description}, vencimento em ${formatPlainDate(payable.dueOn)}`} onClick={onPay}>
          Pagar
        </Button>
      )}
    </li>
  );
}
