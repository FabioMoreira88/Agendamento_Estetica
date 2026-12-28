"use client";

import {
  getCashSession,
  type CashMovement,
  type CashSession,
  type CashSummary,
} from "@agendamento-estetica/api-client";
import { useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { use, useState } from "react";
import { BackLink } from "@/components/back-link";
import { LoadError, PageHeader, RequirePermission } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { Alert, AlertDescription } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { can, type PermissionCode } from "@/lib/access";
import { describeDifference } from "@/lib/cash";
import { formatInstant, formatMoney } from "@/lib/format";
import { CASH_MOVEMENT_LABELS, PAYMENT_METHOD_LABELS } from "@/lib/labels";
import { CloseDialog } from "./close-dialog";
import { JustifyDialog } from "./justify-dialog";
import { MovementDialog } from "./movement-dialog";

export default function CashSessionPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = use(params);
  return (
    <RequirePermission permission="cash:operate">
      <BackLink href="/caixa">Caixa</BackLink>
      <Details id={id} />
    </RequirePermission>
  );
}

function Details({ id }: { id: string }) {
  const [dialog, setDialog] = useState<"SUPPLY" | "WITHDRAWAL" | "close" | "justify">();
  const details = useQuery({
    queryKey: ["cash", id],
    queryFn: async () => (await getCashSession({ path: { id }, throwOnError: true })).data,
  });
  if (details.isError) return <LoadError error={details.error} onRetry={() => details.refetch()} />;
  if (!details.data) return <Skeleton className="h-64 w-full" />;
  const { session, summary, movements } = details.data;
  const { unit } = session;
  const closeDialog = () => setDialog(undefined);

  return (
    <>
      <PageHeader
        title={`Caixa de ${unit.name}`}
        description={[
          `Aberto em ${formatInstant(session.openedAt, unit.timeZone)}, por ${session.openedBy}.`,
          session.closedAt && `Fechado em ${formatInstant(session.closedAt, unit.timeZone)}, por ${session.closedBy}.`,
        ]
          .filter(Boolean)
          .join(" ")}
      >
        {session.open && (
          <div className="flex flex-wrap gap-2">
            <Button variant="outline" onClick={() => setDialog("SUPPLY")}>
              Suprimento
            </Button>
            <Button variant="outline" onClick={() => setDialog("WITHDRAWAL")}>
              Sangria
            </Button>
            <Button onClick={() => setDialog("close")}>Fechar caixa</Button>
          </div>
        )}
      </PageHeader>
      {session.needsJustification && (
        <Alert variant="destructive" className="mb-6">
          <AlertDescription>
            <p>
              {describeDifference(session.difference ?? 0)}. Justifique a diferença para poder abrir o próximo caixa.
            </p>
            <Button variant="outline" size="sm" className="mt-2" onClick={() => setDialog("justify")}>
              Justificar
            </Button>
          </AlertDescription>
        </Alert>
      )}
      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        {summary ? (
          <>
            <Drawer session={session} summary={summary} />
            <Methods summary={summary} />
          </>
        ) : (
          <section aria-labelledby="troco" className="rounded-lg border bg-card p-6 lg:col-span-2">
            <h2 id="troco" className="mb-1 font-semibold">
              Troco inicial
            </h2>
            <p className="text-lg font-semibold tabular-nums">{formatMoney(session.openingAmount)}</p>
            <p className="mt-1 text-sm text-muted-foreground">
              Os totais aparecem depois do fechamento, para não influenciar a contagem.
            </p>
          </section>
        )}
        <section aria-labelledby="movimentos" className="rounded-lg border bg-card p-6 lg:col-span-2">
          <h2 id="movimentos" className="mb-4 font-semibold">
            {session.open ? "Sangrias e suprimentos" : "Movimentações"}
          </h2>
          {movements.length === 0 ? (
            <p className="text-muted-foreground">Nenhum registro.</p>
          ) : (
            <ul className="divide-y">
              {movements.map((movement) => (
                <MovementRow key={movement.id} movement={movement} timeZone={unit.timeZone} />
              ))}
            </ul>
          )}
        </section>
      </div>
      {(dialog === "SUPPLY" || dialog === "WITHDRAWAL") && (
        <MovementDialog session={session} type={dialog} onClose={closeDialog} />
      )}
      {dialog === "close" && <CloseDialog session={session} onClose={closeDialog} />}
      {dialog === "justify" && <JustifyDialog session={session} onClose={closeDialog} />}
    </>
  );
}

function Drawer({ session, summary }: { session: CashSession; summary: CashSummary }) {
  const cash = summary.methods.find(({ method }) => method === "CASH");
  const lines: [string, number][] = [
    ["Troco inicial", session.openingAmount],
    ["Recebido em dinheiro", cash?.received ?? 0],
    ["Devolvido em dinheiro", -(cash?.returned ?? 0)],
    ["Suprimentos", summary.supplied],
    ["Sangrias", -summary.withdrawn],
  ];
  return (
    <section aria-labelledby="dinheiro" className="rounded-lg border bg-card p-6">
      <h2 id="dinheiro" className="mb-4 font-semibold">
        Dinheiro
      </h2>
      <dl className="space-y-2 tabular-nums">
        {lines.map(([label, value]) => (
          <Line key={label} label={label} value={formatMoney(value || 0)} />
        ))}
        <div className="space-y-2 border-t pt-2">
          <Line label="Esperado" value={formatMoney(session.expectedAmount ?? 0)} />
          <Line label="Contado" value={formatMoney(session.countedAmount ?? 0)} />
        </div>
        <div className="border-t pt-2 font-semibold">
          <Line label="Diferença" value={describeDifference(session.difference ?? 0)} />
        </div>
      </dl>
      {session.differenceReason && (
        <p className="mt-3 text-sm break-words text-muted-foreground">
          Justificativa de {session.justifiedBy}: {session.differenceReason}
        </p>
      )}
    </section>
  );
}

function Methods({ summary }: { summary: CashSummary }) {
  return (
    <section aria-labelledby="formas" className="rounded-lg border bg-card p-6">
      <h2 id="formas" className="mb-4 font-semibold">
        Por forma de pagamento
      </h2>
      {summary.methods.length === 0 ? (
        <p className="text-muted-foreground">Nenhum pagamento neste caixa.</p>
      ) : (
        <dl className="space-y-3 tabular-nums">
          {summary.methods.map(({ method, received, returned, net }) => (
            <div key={method} className="flex justify-between gap-4">
              <dt>
                {PAYMENT_METHOD_LABELS[method]}
                {returned > 0 && (
                  <span className="block text-sm text-muted-foreground">
                    Recebido {formatMoney(received)}, devolvido {formatMoney(returned)}
                  </span>
                )}
              </dt>
              <dd className="whitespace-nowrap">{formatMoney(net)}</dd>
            </div>
          ))}
        </dl>
      )}
    </section>
  );
}

function Line({ label, value }: { label: string; value: string }) {
  return (
    <div className="flex justify-between gap-4">
      <dt>{label}</dt>
      <dd className="text-right">{value}</dd>
    </div>
  );
}

/** Onde cada movimentação começou, e quem pode abrir essa página. */
const ORIGINS: Partial<Record<CashMovement["type"], { path: string; permission: PermissionCode | PermissionCode[] }>> = {
  SALE_PAYMENT: { path: "/contas", permission: "sale:read" },
  SALE_REFUND: { path: "/contas", permission: "sale:read" },
  DEPOSIT: { path: "/agenda", permission: ["appointment:read", "appointment:own"] },
  CREDIT_PAYOUT: { path: "/clientes", permission: "client:read" },
};

function MovementRow({ movement, timeZone }: { movement: CashMovement; timeZone: string }) {
  const { profile } = useSession();
  const origin = ORIGINS[movement.type];
  const label = CASH_MOVEMENT_LABELS[movement.type];
  return (
    <li className="flex justify-between gap-4 py-3 first:pt-0 last:pb-0">
      <div className="min-w-0">
        <p>
          {origin && can(profile, origin.permission) ? (
            <Link href={`${origin.path}/${movement.subjectId}`} className="underline underline-offset-4">
              {label}
            </Link>
          ) : (
            label
          )}
          {origin && `, ${PAYMENT_METHOD_LABELS[movement.method]}`}
        </p>
        <p className="text-sm text-muted-foreground tabular-nums">
          {formatInstant(movement.occurredAt, timeZone)}, por {movement.actorName}
        </p>
        {movement.reason && <p className="text-sm break-words text-muted-foreground">{movement.reason}</p>}
      </div>
      <p className="whitespace-nowrap tabular-nums">{formatMoney(movement.amount)}</p>
    </li>
  );
}
