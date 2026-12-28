"use client";

import { listCashSessions, type CashSession } from "@agendamento-estetica/api-client";
import { keepPreviousData, useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { useId, useState } from "react";
import { LoadError, PageHeader, Pagination, RequirePermission } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Skeleton } from "@/components/ui/skeleton";
import { canInUnit } from "@/lib/access";
import { describeDifference } from "@/lib/cash";
import { formatInstant } from "@/lib/format";
import { usePage } from "@/lib/use-page";
import { OpenDialog } from "./open-dialog";

export default function CashPage() {
  return (
    <RequirePermission permission="cash:operate">
      <CashSessions />
    </RequirePermission>
  );
}

function CashSessions() {
  const { profile, unit } = useSession();
  const id = useId();
  const [days, setDays] = useState({ from: "", to: "" });
  const [opening, setOpening] = useState(false);
  const [page, setPage] = usePage(unit?.id);
  const change = (update: Partial<typeof days>) => {
    setDays({ ...days, ...update });
    setPage(0);
  };
  const query = { unitId: unit?.id, from: days.from || undefined, to: days.to || undefined };
  const sessions = useQuery({
    queryKey: ["cash", query, page],
    queryFn: async ({ signal }) =>
      (await listCashSessions({ query: { ...query, page, size: 20 }, signal, throwOnError: true })).data,
    placeholderData: keepPreviousData,
  });
  const units = profile.units.filter((candidate) => canInUnit(profile, "cash:operate", candidate.id));

  return (
    <>
      <PageHeader title="Caixa" description="Cada unidade tem um caixa. Receber ou devolver dinheiro exige o caixa aberto.">
        <Button onClick={() => setOpening(true)}>Abrir caixa</Button>
      </PageHeader>
      <div className="mb-4 flex flex-wrap items-end gap-3">
        <div>
          <Label htmlFor={`${id}-from`} className="mb-1.5">
            De
          </Label>
          <Input
            id={`${id}-from`}
            type="date"
            className="bg-background"
            max={days.to || undefined}
            value={days.from}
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
            min={days.from || undefined}
            value={days.to}
            onChange={(event) => change({ to: event.target.value })}
          />
        </div>
      </div>
      {sessions.isError ? (
        <LoadError error={sessions.error} onRetry={() => sessions.refetch()} />
      ) : !sessions.data ? (
        <Skeleton className="h-64 w-full" />
      ) : sessions.data.items.length === 0 ? (
        <p className="rounded-lg border bg-card p-6 text-muted-foreground">
          {days.from || days.to ? "Nenhum caixa neste período." : "Nenhum caixa foi aberto ainda."}
        </p>
      ) : (
        <div aria-busy={sessions.isPlaceholderData}>
          <ul className="divide-y rounded-lg border bg-card">
            {sessions.data.items.map((session) => (
              <CashRow key={session.id} session={session} />
            ))}
          </ul>
          <Pagination {...sessions.data} onChange={setPage} />
        </div>
      )}
      {opening && <OpenDialog units={units} defaultUnitId={unit?.id} onClose={() => setOpening(false)} />}
    </>
  );
}

function CashRow({ session }: { session: CashSession }) {
  const { unit, open, openedAt, openedBy, closedAt, difference, needsJustification } = session;
  return (
    <li>
      <Link
        href={`/caixa/${session.id}`}
        className="flex flex-wrap items-start justify-between gap-x-6 gap-y-2 p-4 outline-none hover:bg-accent/60 focus-visible:ring-[3px] focus-visible:ring-ring/50"
      >
        <span className="min-w-40 grow basis-0">
          <span className="block font-medium">{unit.name}</span>
          <span className="block text-sm text-muted-foreground tabular-nums">
            Aberto em {formatInstant(openedAt, unit.timeZone)}, por {openedBy}
          </span>
          {closedAt && (
            <span className="block text-sm text-muted-foreground tabular-nums">
              Fechado em {formatInstant(closedAt, unit.timeZone)}
            </span>
          )}
        </span>
        <span className="flex flex-wrap items-center gap-3">
          {difference !== undefined && <span className="text-sm tabular-nums">{describeDifference(difference)}</span>}
          {needsJustification ? (
            <Badge variant="destructive">Falta justificar</Badge>
          ) : (
            <Badge variant={open ? "default" : "secondary"}>{open ? "Aberto" : "Fechado"}</Badge>
          )}
        </span>
      </Link>
    </li>
  );
}
