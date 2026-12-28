"use client";

import {
  getCardReceivablesSummary,
  listCardReceivables,
  type CardReceivable,
  type CardReceivablesSummary,
} from "@agendamento-estetica/api-client";
import { keepPreviousData, useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { useId, useState } from "react";
import { MovementOrigin } from "@/components/movement-origin";
import { LoadError, PageHeader, Pagination, RequirePermission } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { Skeleton } from "@/components/ui/skeleton";
import { canInUnit } from "@/lib/access";
import { sumNet } from "@/lib/card";
import { formatInstant, formatMoney, formatPlainDate } from "@/lib/format";
import { PAYMENT_METHOD_LABELS } from "@/lib/labels";
import { usePage } from "@/lib/use-page";
import { SettleDialog } from "./settle-dialog";
import { TermsDialog } from "./terms-dialog";

export default function CardPage() {
  return (
    <RequirePermission permission="card:manage">
      <Receivables />
    </RequirePermission>
  );
}

const STATUS = { PENDING: "A receber", SETTLED: "Conferidas", CANCELLED: "Estornadas" };

type Status = keyof typeof STATUS;

function Receivables() {
  const { profile, unit } = useSession();
  const id = useId();
  const [filters, setFilters] = useState<{ status: Status; from: string; to: string }>({
    status: "PENDING",
    from: "",
    to: "",
  });
  const [dialog, setDialog] = useState<"terms" | "settle">();
  const [chosen, setChosen] = useState<CardReceivable[]>([]);
  const [page, setPage] = usePage(unit?.id);
  // As parcelas de um depósito são da mesma unidade, então trocar de unidade recomeça a escolha.
  const selected = chosen.filter((receivable) => !unit || receivable.unit.id === unit.id);
  const change = (update: Partial<typeof filters>) => {
    setFilters({ ...filters, ...update });
    setPage(0);
  };
  const query = {
    unitId: unit?.id,
    status: filters.status,
    from: filters.from || undefined,
    to: filters.to || undefined,
  };
  const receivables = useQuery({
    queryKey: ["card", "receivables", query, page],
    queryFn: async ({ signal }) =>
      (await listCardReceivables({ query: { ...query, page, size: 20 }, signal, throwOnError: true })).data,
    placeholderData: keepPreviousData,
  });
  const summary = useQuery({
    queryKey: ["card", "summary", unit?.id],
    queryFn: async () => (await getCardReceivablesSummary({ query: { unitId: unit?.id }, throwOnError: true })).data,
  });
  const units = profile.units.filter((candidate) => canInUnit(profile, "card:manage", candidate.id));
  const toggle = (receivable: CardReceivable, checked: boolean) =>
    setChosen(
      checked ? [...selected, receivable] : selected.filter((candidate) => candidate.id !== receivable.id),
    );

  return (
    <>
      <PageHeader
        title="Recebimentos do cartão"
        description="Cada venda no cartão ou por link gera as parcelas que a operadora deve depositar."
      >
        <div className="flex flex-wrap gap-2">
          <Button variant="outline" asChild>
            <Link href="/cartao/depositos">Depósitos conferidos</Link>
          </Button>
          <Button variant="outline" onClick={() => setDialog("terms")}>
            Taxas e prazos
          </Button>
        </div>
      </PageHeader>
      {summary.data && <Summary summary={summary.data} />}
      <div className="mb-4 flex flex-wrap items-end gap-3">
        <div>
          <Label htmlFor={`${id}-status`} className="mb-1.5">
            Situação
          </Label>
          <Select value={filters.status} onValueChange={(status) => change({ status: status as Status })}>
            <SelectTrigger id={`${id}-status`} className="bg-background">
              <SelectValue />
            </SelectTrigger>
            <SelectContent>
              {Object.entries(STATUS).map(([value, label]) => (
                <SelectItem key={value} value={value}>
                  {label}
                </SelectItem>
              ))}
            </SelectContent>
          </Select>
        </div>
        <div>
          <Label htmlFor={`${id}-from`} className="mb-1.5">
            Previstas de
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
      {receivables.isError ? (
        <LoadError error={receivables.error} onRetry={() => receivables.refetch()} />
      ) : !receivables.data ? (
        <Skeleton className="h-64 w-full" />
      ) : receivables.data.items.length === 0 ? (
        <p className="rounded-lg border bg-card p-6 text-muted-foreground">Nenhuma parcela com estes filtros.</p>
      ) : (
        <div aria-busy={receivables.isPlaceholderData}>
          <ul className="divide-y rounded-lg border bg-card">
            {receivables.data.items.map((receivable) => (
              <ReceivableRow
                key={receivable.id}
                receivable={receivable}
                showUnit={!unit && profile.units.length > 1}
                checked={selected.some((candidate) => candidate.id === receivable.id)}
                disabled={selected.length > 0 && selected[0]?.unit.id !== receivable.unit.id}
                onCheckedChange={(checked) => toggle(receivable, checked)}
              />
            ))}
          </ul>
          <Pagination {...receivables.data} onChange={setPage} />
        </div>
      )}
      {selected.length > 0 && (
        <div className="sticky bottom-4 mt-4 flex flex-wrap items-center justify-between gap-3 rounded-lg border bg-card p-4 shadow-lg">
          <p className="tabular-nums">
            {selected.length === 1 ? "1 parcela" : `${selected.length} parcelas`}, esperado{" "}
            {formatMoney(sumNet(selected))}
          </p>
          <div className="flex gap-2">
            <Button variant="outline" onClick={() => setChosen([])}>
              Limpar
            </Button>
            <Button onClick={() => setDialog("settle")}>Conferir depósito</Button>
          </div>
        </div>
      )}
      {dialog === "terms" && (
        <TermsDialog units={units} defaultUnitId={unit?.id} onClose={() => setDialog(undefined)} />
      )}
      {dialog === "settle" && (
        <SettleDialog receivables={selected} onSettled={() => setChosen([])} onClose={() => setDialog(undefined)} />
      )}
    </>
  );
}

function Summary({ summary }: { summary: CardReceivablesSummary }) {
  const values: [string, number][] = [
    ["Atrasado", summary.overdue],
    ["Próximos 30 dias", summary.nextThirtyDays],
    ["Total a receber", summary.total],
  ];
  return (
    <dl className="mb-6 grid grid-cols-1 gap-3 sm:grid-cols-3">
      {values.map(([label, value]) => (
        <div key={label} className="rounded-lg border bg-card p-4">
          <dt className="text-sm text-muted-foreground">{label}</dt>
          <dd className="text-lg font-semibold tabular-nums">{formatMoney(value)}</dd>
        </div>
      ))}
    </dl>
  );
}

function ReceivableRow({
  receivable,
  showUnit,
  checked,
  disabled,
  onCheckedChange,
}: {
  receivable: CardReceivable;
  showUnit: boolean;
  checked: boolean;
  disabled: boolean;
  onCheckedChange: (checked: boolean) => void;
}) {
  const { unit, type, method, installment, installments, authorizationCode, amount, feePercent, fee } = receivable;
  const day = formatPlainDate(receivable.dueOn);
  return (
    <li className="flex items-start gap-3 p-4">
      {receivable.status === "PENDING" && (
        <Checkbox
          className="mt-1"
          aria-label={`Escolher a parcela de ${formatMoney(receivable.net)} de ${day}`}
          checked={checked}
          disabled={disabled}
          onCheckedChange={(value) => onCheckedChange(value === true)}
        />
      )}
      <div className="flex min-w-0 grow flex-wrap justify-between gap-x-6 gap-y-2">
        <div className="min-w-40 grow basis-0">
          <p className="flex flex-wrap items-center gap-2 font-medium tabular-nums">
            {day} {receivable.overdue && <Badge variant="destructive">Atrasada</Badge>}
          </p>
          <p className="text-sm">
            <MovementOrigin type={type} subjectId={receivable.subjectId} />, {PAYMENT_METHOD_LABELS[method]}
            {installments > 1 && `, parcela ${installment} de ${installments}`}
          </p>
          <p className="text-sm break-words text-muted-foreground tabular-nums">
            Registrado em {formatInstant(receivable.soldAt, unit.timeZone)}
            {authorizationCode && `, código ${authorizationCode}`}
          </p>
          {showUnit && <p className="text-sm text-muted-foreground">{unit.name}</p>}
        </div>
        <div className="tabular-nums sm:text-right">
          <p className="font-medium">{formatMoney(receivable.net)}</p>
          <p className="text-sm text-muted-foreground">
            {feePercent === undefined
              ? "Taxa não cadastrada"
              : `${formatMoney(amount)} menos ${formatMoney(fee)} de taxa`}
          </p>
          {receivable.refunded > 0 && (
            <p className="text-sm text-muted-foreground">Estornado {formatMoney(receivable.refunded)}</p>
          )}
        </div>
      </div>
    </li>
  );
}
