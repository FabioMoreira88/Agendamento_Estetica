"use client";

import { getCashFlow, type CashFlow } from "@agendamento-estetica/api-client";
import { keepPreviousData, useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { useId, useState } from "react";
import { LoadError, PageHeader, RequirePermission } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Skeleton } from "@/components/ui/skeleton";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { can } from "@/lib/access";
import { todayIn } from "@/lib/card";
import { addDays, monthPeriod } from "@/lib/cash-flow";
import { formatMoney, formatPlainDate } from "@/lib/format";
import { CASH_FLOW_CATEGORY_LABELS } from "@/lib/labels";
import { cn } from "@/lib/utils";
import { BalanceDialog } from "./balance-dialog";

export default function CashFlowPage() {
  return (
    <RequirePermission permission="cash-flow:manage">
      <CashFlowDetails />
    </RequirePermission>
  );
}

function CashFlowDetails() {
  const { profile, unit } = useSession();
  const id = useId();
  const [today] = useState(() => todayIn((unit ?? profile.units[0])?.timeZone ?? "America/Sao_Paulo"));
  const [period, setPeriod] = useState(() => monthPeriod(today));
  const [changingBalance, setChangingBalance] = useState(false);
  const flow = useQuery({
    queryKey: ["cash-flow", "period", unit?.id, period],
    queryFn: async ({ signal }) =>
      (await getCashFlow({ query: { unitId: unit?.id, ...period }, signal, throwOnError: true })).data,
    placeholderData: keepPreviousData,
    // Muda com quase tudo o que é feito nas outras telas.
    staleTime: 0,
  });
  const shortcuts = [
    { label: "Este mês", period: monthPeriod(today) },
    { label: "Próximos 30 dias", period: { from: today, to: addDays(today, 30) } },
    { label: "Próximos 90 dias", period: { from: today, to: addDays(today, 90) } },
  ];

  return (
    <>
      <PageHeader
        title="Fluxo de caixa"
        description="O dinheiro que entrou e saiu, e o que ainda deve entrar e sair. O cartão conta no dia em que a operadora deposita."
      >
        <Button variant="outline" onClick={() => setChangingBalance(true)}>
          Saldo inicial
        </Button>
      </PageHeader>
      <div className="mb-6 flex flex-wrap items-end gap-3">
        {(["from", "to"] as const).map((field) => (
          <div key={field}>
            <Label htmlFor={`${id}-${field}`} className="mb-1.5">
              {field === "from" ? "De" : "Até"}
            </Label>
            <Input
              id={`${id}-${field}`}
              type="date"
              className="bg-background"
              value={period[field]}
              onChange={(event) => event.target.value && setPeriod({ ...period, [field]: event.target.value })}
            />
          </div>
        ))}
        <div className="flex flex-wrap gap-2">
          {shortcuts.map((shortcut) => (
            <Button
              key={shortcut.label}
              variant="outline"
              aria-pressed={shortcut.period.from === period.from && shortcut.period.to === period.to}
              className="aria-pressed:bg-accent"
              onClick={() => setPeriod(shortcut.period)}
            >
              {shortcut.label}
            </Button>
          ))}
        </div>
      </div>
      {flow.isError ? (
        <LoadError error={flow.error} onRetry={() => flow.refetch()} />
      ) : !flow.data ? (
        <Skeleton className="h-96 w-full" />
      ) : (
        <div className="grid gap-8" aria-busy={flow.isPlaceholderData}>
          <Totals flow={flow.data} />
          <WithoutDate flow={flow.data} />
          <Days flow={flow.data} />
        </div>
      )}
      {changingBalance && <BalanceDialog onClose={() => setChangingBalance(false)} />}
    </>
  );
}

function Totals({ flow }: { flow: CashFlow }) {
  const { profile } = useSession();
  const isShown = ({ category, done, expected }: CashFlow["totals"][number]) =>
    category !== "COMMISSIONS" || profile.commissionsEnabled || done !== 0 || expected !== 0;
  const known = flow.openingBalance !== undefined;
  return (
    <section aria-label="Resumo do período">
      <dl className="mb-3 grid grid-cols-1 gap-3 sm:grid-cols-2">
        <div className="rounded-lg border bg-card p-4">
          <dt className="text-sm text-muted-foreground">Saldo em {formatPlainDate(flow.from)}, no começo do dia</dt>
          <dd className="mt-1 text-xl font-semibold tabular-nums">
            {flow.openingBalance === undefined ? "Não informado" : formatMoney(flow.openingBalance)}
          </dd>
        </div>
        <div className="rounded-lg border bg-card p-4">
          <dt className="text-sm text-muted-foreground">
            {known ? `Saldo previsto em ${formatPlainDate(flow.to)}, no fim do dia` : "Resultado previsto do período"}
          </dt>
          <dd className="mt-1 text-xl font-semibold tabular-nums">{formatMoney(flow.closingBalance)}</dd>
        </div>
      </dl>
      {!known && (
        <p className="mb-3 text-sm text-muted-foreground">
          Informe o saldo inicial de cada unidade para ver quanto há em cada dia. Até lá, a conta começa do zero.
        </p>
      )}
      <div className="rounded-lg border bg-card">
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Origem</TableHead>
              <TableHead className="text-right">Realizado</TableHead>
              <TableHead className="text-right">Previsto</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {flow.totals.filter(isShown).map(({ category, done, expected }) => (
              <TableRow key={category}>
                <TableCell className="whitespace-normal">{CASH_FLOW_CATEGORY_LABELS[category]}</TableCell>
                <TableCell className="text-right tabular-nums">{formatMoney(done)}</TableCell>
                <TableCell className="text-right tabular-nums">{formatMoney(expected)}</TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </div>
    </section>
  );
}

function WithoutDate({ flow: { owedByClients, payableCommissions } }: { flow: CashFlow }) {
  const { profile } = useSession();
  const items = [
    {
      label: "Clientes ainda devem",
      value: owedByClients,
      href: can(profile, "sale:read") ? "/contas" : undefined,
      link: "Ver contas",
    },
    {
      label: "Comissões a pagar",
      value: payableCommissions,
      href: can(profile, "commission:manage") ? "/comissoes" : undefined,
      link: "Ver comissões",
      hidden: !profile.commissionsEnabled && payableCommissions === 0,
    },
  ].filter(({ hidden }) => !hidden);
  return (
    <section aria-labelledby="without-date-title">
      <h2 id="without-date-title" className="font-semibold">
        Sem data prevista
      </h2>
      <p className="mb-3 text-sm text-muted-foreground">Estes valores são de hoje e não entram no saldo previsto.</p>
      <ul className="divide-y rounded-lg border bg-card">
        {items.map(({ label, value, href, link }) => (
          <li key={label} className="flex flex-wrap items-center justify-between gap-x-6 gap-y-1 p-4">
            <div>
              <p>{label}</p>
              {href && (
                <Button variant="link" size="sm" className="h-auto p-0" asChild>
                  <Link href={href}>{link}</Link>
                </Button>
              )}
            </div>
            <p className="font-medium tabular-nums">{formatMoney(value)}</p>
          </li>
        ))}
      </ul>
    </section>
  );
}

function Days({ flow }: { flow: CashFlow }) {
  return (
    <section aria-labelledby="days-title">
      <h2 id="days-title" className="mb-3 font-semibold">
        Dia a dia
      </h2>
      {flow.days.length === 0 ? (
        <p className="rounded-lg border bg-card p-6 text-muted-foreground">Nenhum movimento neste período.</p>
      ) : (
        <ul className="divide-y rounded-lg border bg-card">
          {flow.days.map((day) => {
            const parts = [
              { label: "Entrou", value: day.received },
              { label: "Saiu", value: day.paid },
              { label: "Deve entrar", value: day.expectedIn },
              { label: "Deve sair", value: day.expectedOut },
            ].filter(({ value }) => value !== 0);
            return (
              <li key={day.day} className="flex items-start justify-between gap-6 p-4">
                <div className="min-w-0">
                  <p className="font-medium tabular-nums">{formatPlainDate(day.day)}</p>
                  <ul className="flex flex-wrap gap-x-4 text-sm text-muted-foreground tabular-nums">
                    {parts.map(({ label, value }) => (
                      <li key={label}>
                        {label} {formatMoney(value)}
                      </li>
                    ))}
                  </ul>
                </div>
                <div className="shrink-0 text-right">
                  <p className={cn("font-medium tabular-nums", day.balance < 0 && "text-destructive")}>
                    {formatMoney(day.balance)}
                  </p>
                  <p className="text-sm text-muted-foreground">
                    {flow.openingBalance === undefined ? "acumulado" : "saldo"}
                  </p>
                </div>
              </li>
            );
          })}
        </ul>
      )}
    </section>
  );
}
