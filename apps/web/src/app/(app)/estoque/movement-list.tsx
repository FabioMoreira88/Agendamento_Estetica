"use client";

import { listStockMovements, type ListStockMovementsData, type StockMovement } from "@agendamento-estetica/api-client";
import { keepPreviousData, useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { useState } from "react";
import { LoadError, Pagination } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { can } from "@/lib/access";
import { formatInstant, formatMoney } from "@/lib/format";
import { STOCK_KIND_LABELS } from "@/lib/labels";
import { describeLot, formatQuantity } from "@/lib/stock";
import { ReverseDialog } from "./reverse-dialog";

type Query = Omit<NonNullable<ListStockMovementsData["query"]>, "page" | "size">;

/** Troque a key ao mudar os filtros, para voltar à primeira página. */
export function MovementList({ query, showProduct = true, showUnit }: { query: Query; showProduct?: boolean; showUnit?: boolean }) {
  const [page, setPage] = useState(0);
  const [reversing, setReversing] = useState<StockMovement>();
  const movements = useQuery({
    queryKey: ["stock", "movements", query, page],
    queryFn: async ({ signal }) =>
      (await listStockMovements({ query: { ...query, page, size: 20 }, signal, throwOnError: true })).data,
    placeholderData: keepPreviousData,
    staleTime: 0,
  });
  if (movements.isError) return <LoadError error={movements.error} onRetry={() => movements.refetch()} />;
  if (!movements.data) return <Skeleton className="h-64 w-full" />;
  if (movements.data.items.length === 0) {
    return <p className="rounded-lg border bg-card p-6 text-muted-foreground">Nenhuma movimentação.</p>;
  }
  return (
    <div aria-busy={movements.isPlaceholderData}>
      <ul className="divide-y rounded-lg border bg-card">
        {movements.data.items.map((movement) => (
          <li key={movement.id} className="flex flex-wrap items-start justify-between gap-x-6 gap-y-3 p-4">
            <div className="min-w-36 grow basis-0">
              <p className="font-medium break-words">
                {showProduct ? movement.product.name : STOCK_KIND_LABELS[movement.kind]}
              </p>
              {showProduct && <p className="text-sm">{STOCK_KIND_LABELS[movement.kind]}</p>}
              <Origin movement={movement} />
              <p className="text-sm text-muted-foreground tabular-nums">
                {formatInstant(movement.createdAt, movement.unit.timeZone)}, por {movement.createdBy}
                {showUnit && `, em ${movement.unit.name}`}
              </p>
              {movement.reversible && (
                <Button variant="outline" size="sm" className="mt-2" onClick={() => setReversing(movement)}>
                  Desfazer <span className="sr-only">a entrada de {movement.product.name}</span>
                </Button>
              )}
            </div>
            <div className="text-right tabular-nums">
              <p className="font-medium">
                {movement.quantity > 0 && "+"}
                {formatQuantity(movement.quantity, movement.product.measure)}
              </p>
              <p className="text-sm text-muted-foreground">{formatMoney(movement.cost)}</p>
              <p className="text-sm text-muted-foreground">
                Saldo: {formatQuantity(movement.balanceAfter, movement.product.measure)}
              </p>
            </div>
          </li>
        ))}
      </ul>
      <Pagination {...movements.data} onChange={setPage} />
      {reversing && <ReverseDialog movement={reversing} onClose={() => setReversing(undefined)} />}
    </div>
  );
}

function Origin({ movement }: { movement: StockMovement }) {
  const { profile } = useSession();
  const { appointmentId, serviceName, supplierName, document, lotCode, expiresOn, reason } = movement;
  return (
    <div className="text-sm break-words text-muted-foreground">
      {appointmentId && (
        <p>
          {can(profile, "appointment:read") ? (
            <Link href={`/agenda/${appointmentId}`} className="underline underline-offset-4">
              {serviceName}
            </Link>
          ) : (
            serviceName
          )}
        </p>
      )}
      {(supplierName || document) && <p>{[supplierName, document].filter(Boolean).join(", ")}</p>}
      {expiresOn && <p>{describeLot({ code: lotCode, expiresOn })}</p>}
      {reason && <p>{reason}</p>}
    </div>
  );
}
