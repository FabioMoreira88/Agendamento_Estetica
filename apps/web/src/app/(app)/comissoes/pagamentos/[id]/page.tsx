"use client";

import { getCommissionPayout } from "@agendamento-estetica/api-client";
import { useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { useParams } from "next/navigation";
import { useState } from "react";
import { BackLink } from "@/components/back-link";
import { LoadError, PageHeader, RequirePermission } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { canInUnit, COMMISSIONS } from "@/lib/access";
import { formatInstant, formatMoney, formatPlainDate } from "@/lib/format";
import { ReverseDialog } from "./reverse-dialog";

export default function PayoutPage() {
  const { id } = useParams<{ id: string }>();
  return (
    <RequirePermission permission={COMMISSIONS}>
      <BackLink href="/comissoes/pagamentos">Pagamentos de comissões</BackLink>
      <Payout id={id} />
    </RequirePermission>
  );
}

function Payout({ id }: { id: string }) {
  const { profile } = useSession();
  const [reversing, setReversing] = useState(false);
  const details = useQuery({
    queryKey: ["commissions", "payouts", id],
    queryFn: async () => (await getCommissionPayout({ path: { id }, throwOnError: true })).data,
  });
  if (details.isError) return <LoadError error={details.error} onRetry={() => details.refetch()} />;
  if (!details.data) return <Skeleton className="h-64 w-full" />;
  const { payout, items } = details.data;
  const { unit, reversedAt } = payout;

  return (
    <>
      <PageHeader
        title={`Comissões de ${payout.professional.name}`}
        description={`${unit.name}, atendimentos até ${formatPlainDate(payout.until)}`}
      >
        {reversedAt ? (
          <Badge variant="outline">Desfeito</Badge>
        ) : (
          canInUnit(profile, "commission:manage", unit.id) && (
            <Button variant="outline" onClick={() => setReversing(true)}>
              Desfazer
            </Button>
          )
        )}
      </PageHeader>
      <div className="mb-6 rounded-lg border bg-card p-6">
        <p className="text-2xl font-semibold tabular-nums">{formatMoney(payout.amount)}</p>
        <p className="mt-1 text-sm text-muted-foreground tabular-nums">
          Pago em {formatPlainDate(payout.paidOn)}, registrado por {payout.createdBy} em{" "}
          {formatInstant(payout.createdAt, unit.timeZone)}
        </p>
        {payout.note && <p className="mt-2 text-sm break-words">{payout.note}</p>}
        {reversedAt && (
          <p className="mt-2 text-sm break-words">
            Desfeito por {payout.reversedBy} em {formatInstant(reversedAt, unit.timeZone)}: {payout.reversalReason}
          </p>
        )}
      </div>
      <h2 className="mb-3 font-semibold">{items.length === 1 ? "1 serviço" : `${items.length} serviços`}</h2>
      <ul className="divide-y rounded-lg border bg-card">
        {items.map((item, index) => (
          <li key={index} className="flex items-start justify-between gap-6 p-4">
            <div className="min-w-0">
              <Link
                href={`/agenda/${item.appointmentId}`}
                className="rounded-sm font-medium break-words underline-offset-4 outline-none hover:underline focus-visible:ring-[3px] focus-visible:ring-ring/50"
              >
                {item.service}
              </Link>
              <p className="text-sm text-muted-foreground tabular-nums">
                {formatPlainDate(item.performedOn)}
                {item.amount < 0 && ", desconto de um valor devolvido ao cliente"}
              </p>
            </div>
            <p className="shrink-0 tabular-nums">{formatMoney(item.amount)}</p>
          </li>
        ))}
      </ul>
      {reversing && <ReverseDialog payout={payout} onClose={() => setReversing(false)} />}
    </>
  );
}
