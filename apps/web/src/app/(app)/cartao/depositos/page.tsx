"use client";

import { listCardSettlements, type CardSettlement } from "@agendamento-estetica/api-client";
import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { useState } from "react";
import { BackLink } from "@/components/back-link";
import { LoadError, PageHeader, Pagination, RequirePermission } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { describeDifference } from "@/lib/cash";
import { formatInstant, formatMoney, formatPlainDate } from "@/lib/format";
import { usePage } from "@/lib/use-page";
import { ReverseDialog } from "./reverse-dialog";

export default function SettlementsPage() {
  return (
    <RequirePermission permission="card:manage">
      <BackLink href="/cartao">Recebimentos do cartão</BackLink>
      <Settlements />
    </RequirePermission>
  );
}

function Settlements() {
  const { profile, unit } = useSession();
  const [page, setPage] = usePage(unit?.id);
  const [reversing, setReversing] = useState<CardSettlement>();
  const settlements = useQuery({
    queryKey: ["card", "settlements", unit?.id, page],
    queryFn: async ({ signal }) =>
      (await listCardSettlements({ query: { unitId: unit?.id, page, size: 20 }, signal, throwOnError: true })).data,
    placeholderData: keepPreviousData,
  });

  return (
    <>
      <PageHeader title="Depósitos conferidos" description="O que a operadora depositou, comparado com o esperado." />
      {settlements.isError ? (
        <LoadError error={settlements.error} onRetry={() => settlements.refetch()} />
      ) : !settlements.data ? (
        <Skeleton className="h-64 w-full" />
      ) : settlements.data.items.length === 0 ? (
        <p className="rounded-lg border bg-card p-6 text-muted-foreground">Nenhum depósito conferido ainda.</p>
      ) : (
        <div aria-busy={settlements.isPlaceholderData}>
          <ul className="divide-y rounded-lg border bg-card">
            {settlements.data.items.map((settlement) => (
              <SettlementRow
                key={settlement.id}
                settlement={settlement}
                showUnit={!unit && profile.units.length > 1}
                onReverse={() => setReversing(settlement)}
              />
            ))}
          </ul>
          <Pagination {...settlements.data} onChange={setPage} />
        </div>
      )}
      {reversing && <ReverseDialog settlement={reversing} onClose={() => setReversing(undefined)} />}
    </>
  );
}

function SettlementRow({
  settlement,
  showUnit,
  onReverse,
}: {
  settlement: CardSettlement;
  showUnit: boolean;
  onReverse: () => void;
}) {
  const { unit, items, difference, reversedAt } = settlement;
  return (
    <li className="flex flex-wrap items-start justify-between gap-x-6 gap-y-3 p-4">
      <div className="min-w-40 grow basis-0">
        <p className="font-medium tabular-nums">{formatPlainDate(settlement.receivedOn)}</p>
        <p className="text-sm text-muted-foreground tabular-nums">
          {items === 1 ? "1 parcela" : `${items} parcelas`}, conferido por {settlement.settledBy} em{" "}
          {formatInstant(settlement.settledAt, unit.timeZone)}
        </p>
        {showUnit && <p className="text-sm text-muted-foreground">{unit.name}</p>}
        {settlement.differenceReason && (
          <p className="text-sm break-words text-muted-foreground">Motivo da diferença: {settlement.differenceReason}</p>
        )}
        {reversedAt && (
          <p className="text-sm break-words text-muted-foreground">
            Desfeito por {settlement.reversedBy} em {formatInstant(reversedAt, unit.timeZone)}:{" "}
            {settlement.reversalReason}
          </p>
        )}
      </div>
      <div className="tabular-nums sm:text-right">
        <p className="font-medium">{formatMoney(settlement.receivedAmount)}</p>
        {difference !== 0 && <p className="text-sm text-muted-foreground">{describeDifference(difference)}</p>}
      </div>
      <div className="sm:w-24 sm:text-right">
        {reversedAt ? (
          <Badge variant="outline">Desfeito</Badge>
        ) : (
          <Button variant="outline" size="sm" onClick={onReverse}>
            Desfazer
          </Button>
        )}
      </div>
    </li>
  );
}
