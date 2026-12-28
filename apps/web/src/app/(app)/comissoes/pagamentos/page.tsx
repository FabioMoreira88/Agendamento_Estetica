"use client";

import { listCommissionPayouts, type CommissionPayout } from "@agendamento-estetica/api-client";
import { keepPreviousData, useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { BackLink } from "@/components/back-link";
import { LoadError, PageHeader, Pagination, RequirePermission } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { Badge } from "@/components/ui/badge";
import { Skeleton } from "@/components/ui/skeleton";
import { COMMISSIONS } from "@/lib/access";
import { formatMoney, formatPlainDate } from "@/lib/format";
import { usePage } from "@/lib/use-page";

export default function PayoutsPage() {
  return (
    <RequirePermission permission={COMMISSIONS}>
      <BackLink href="/comissoes">Comissões</BackLink>
      <Payouts />
    </RequirePermission>
  );
}

function Payouts() {
  const { profile, unit } = useSession();
  const [page, setPage] = usePage(unit?.id);
  const payouts = useQuery({
    queryKey: ["commissions", "payouts", unit?.id, page],
    queryFn: async ({ signal }) =>
      (await listCommissionPayouts({ query: { unitId: unit?.id, page, size: 20 }, signal, throwOnError: true })).data,
    placeholderData: keepPreviousData,
  });

  return (
    <>
      <PageHeader title="Pagamentos de comissões" description="Abra um pagamento para ver os serviços que entraram nele." />
      {payouts.isError ? (
        <LoadError error={payouts.error} onRetry={() => payouts.refetch()} />
      ) : !payouts.data ? (
        <Skeleton className="h-64 w-full" />
      ) : payouts.data.items.length === 0 ? (
        <p className="rounded-lg border bg-card p-6 text-muted-foreground">Nenhum pagamento registrado ainda.</p>
      ) : (
        <div aria-busy={payouts.isPlaceholderData}>
          <ul className="divide-y rounded-lg border bg-card">
            {payouts.data.items.map((payout) => (
              <PayoutRow key={payout.id} payout={payout} showUnit={!unit && profile.units.length > 1} />
            ))}
          </ul>
          <Pagination {...payouts.data} onChange={setPage} />
        </div>
      )}
    </>
  );
}

function PayoutRow({ payout, showUnit }: { payout: CommissionPayout; showUnit: boolean }) {
  return (
    <li>
      <Link
        href={`/comissoes/pagamentos/${payout.id}`}
        className="flex flex-wrap items-start justify-between gap-x-6 gap-y-2 p-4 outline-none hover:bg-accent focus-visible:ring-[3px] focus-visible:ring-ring/50"
      >
        <div className="min-w-40 grow basis-0">
          <p className="flex flex-wrap items-center gap-2 font-medium break-words">
            {payout.professional.name} {payout.reversedAt && <Badge variant="outline">Desfeito</Badge>}
          </p>
          <p className="text-sm text-muted-foreground tabular-nums">
            Pago em {formatPlainDate(payout.paidOn)}, atendimentos até {formatPlainDate(payout.until)}
          </p>
          {showUnit && <p className="text-sm text-muted-foreground">{payout.unit.name}</p>}
        </div>
        <p className="font-medium tabular-nums">{formatMoney(payout.amount)}</p>
      </Link>
    </li>
  );
}
