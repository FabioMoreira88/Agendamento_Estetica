"use client";

import {
  getDashboard,
  listProfessionals,
  listServices,
  type Dashboard,
  type DashboardRevenue,
} from "@agendamento-estetica/api-client";
import { keepPreviousData, useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { useState } from "react";
import { OptionFilter, PeriodFields, type Period } from "@/components/filters";
import { LoadError, PageHeader, RequirePermission } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { can } from "@/lib/access";
import { todayIn } from "@/lib/card";
import { intervalsFor, periodShortcuts, type Interval } from "@/lib/dashboard";
import { formatMoney, formatPlainDate } from "@/lib/format";
import { everyPage } from "@/lib/pages";
import { Goals } from "./goals";
import { RevenueChart } from "./revenue-chart";

export default function DashboardPage() {
  return (
    <RequirePermission permission="report:read">
      <ManagementDashboard />
    </RequirePermission>
  );
}

function ManagementDashboard() {
  const { profile, unit } = useSession();
  const [today] = useState(() => todayIn((unit ?? profile.units[0])?.timeZone ?? "America/Sao_Paulo"));
  const shortcuts = periodShortcuts(today);
  const [period, setPeriod] = useState<Period>(() => shortcuts[2]!.period);
  const [chosenInterval, setChosenInterval] = useState<Interval>();
  const [professionalId, setProfessionalId] = useState<string>();
  const [serviceId, setServiceId] = useState<string>();
  const intervals = intervalsFor(period);
  const interval = chosenInterval ?? intervals[0]!;
  const changePeriod = (next: Period) => {
    setPeriod(next);
    setChosenInterval(undefined);
  };

  const picksProfessional = can(profile, "professional:read");
  const picksService = can(profile, "catalog:read");
  const professionals = useQuery({
    queryKey: ["professionals", "names"],
    queryFn: () => everyPage((page) => listProfessionals({ query: { page, size: 100 }, throwOnError: true })),
    enabled: picksProfessional,
  });
  const services = useQuery({
    queryKey: ["services", "names"],
    queryFn: () => everyPage((page) => listServices({ query: { page, size: 100 }, throwOnError: true })),
    enabled: picksService,
  });
  const query = { unitId: unit?.id, ...period, professionalId, serviceId, interval };
  const dashboard = useQuery({
    queryKey: ["dashboard", query],
    queryFn: async ({ signal }) => (await getDashboard({ query, signal, throwOnError: true })).data,
    placeholderData: keepPreviousData,
    // Muda com quase tudo o que é feito nas outras telas.
    staleTime: 0,
  });

  return (
    <>
      <PageHeader title="Painel" description="O que aconteceu no período, com os mesmos números dos relatórios." />
      <div className="mb-6 flex flex-wrap items-end gap-3">
        <div className="flex w-full flex-wrap gap-2">
          {shortcuts.map((shortcut) => (
            <Button
              key={shortcut.label}
              variant="outline"
              aria-pressed={shortcut.period.from === period.from && shortcut.period.to === period.to}
              className="aria-pressed:bg-accent"
              onClick={() => changePeriod(shortcut.period)}
            >
              {shortcut.label}
            </Button>
          ))}
        </div>
        <PeriodFields period={period} onChange={changePeriod} />
        {picksProfessional && (
          <OptionFilter
            label="Profissional"
            options={professionals.data ?? []}
            value={professionalId}
            onChange={setProfessionalId}
          />
        )}
        {picksService && (
          <OptionFilter label="Serviço" options={services.data ?? []} value={serviceId} onChange={setServiceId} />
        )}
      </div>
      {dashboard.isError ? (
        <LoadError error={dashboard.error} onRetry={() => dashboard.refetch()} />
      ) : !dashboard.data ? (
        <Skeleton className="h-[40rem] w-full" />
      ) : (
        <div
          className="grid grid-cols-1 gap-8 transition-opacity aria-busy:opacity-60"
          aria-busy={dashboard.isPlaceholderData}
        >
          <Highlights dashboard={dashboard.data} />
          <RevenueChart revenue={dashboard.data.revenue} intervals={intervals} onInterval={setChosenInterval} />
          <div className="grid grid-cols-1 gap-8 lg:grid-cols-3">
            <Ranking
              title="Agendamentos"
              empty="Nenhum horário marcado neste período."
              rows={appointmentRows(dashboard.data)}
            />
            <Ranking
              title="Serviços mais realizados"
              empty="Nenhum serviço realizado neste período."
              rows={dashboard.data.services.map(({ id, name, quantity, revenue }) => ({
                key: id,
                label: name,
                size: quantity,
                value: quantity.toLocaleString("pt-BR"),
                detail: formatMoney(revenue),
              }))}
            />
            <Ranking
              title="Profissionais com maior faturamento"
              empty="Nenhum faturamento neste período."
              rows={dashboard.data.professionals.map(({ id, name, appointments, revenue }) => ({
                key: id,
                label: name,
                size: revenue,
                value: formatMoney(revenue),
                detail: appointments === 1 ? "1 atendimento" : `${appointments} atendimentos`,
              }))}
            />
          </div>
          {dashboard.data.finances ? (
            <Finances finances={dashboard.data.finances} />
          ) : (
            <p className="text-sm text-muted-foreground">
              As contas da unidade não aparecem com filtro de profissional ou de serviço, porque não pertencem a um só.
            </p>
          )}
        </div>
      )}
      <Goals currentMonth={today.slice(0, 7)} />
    </>
  );
}

function Highlights({ dashboard: { revenue, appointments } }: { dashboard: Dashboard }) {
  return (
    <dl className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-4">
      <Tile label="Faturamento" value={formatMoney(revenue.total)} hint={describeChange(revenue.previous)} />
      <Tile
        label="Ticket médio"
        value={revenue.averageTicket === undefined ? "Sem atendimentos" : formatMoney(revenue.averageTicket)}
        hint="Por atendimento"
      />
      <Tile
        label="Atendimentos concluídos"
        value={appointments.completed.toLocaleString("pt-BR")}
        hint={`De ${appointments.total.toLocaleString("pt-BR")} marcados`}
      />
      <Tile
        label="Cancelamentos e faltas"
        value={`${appointments.cancelled.toLocaleString("pt-BR")} e ${appointments.noShow.toLocaleString("pt-BR")}`}
        hint="Pela data marcada"
      />
    </dl>
  );
}

function describeChange(previous: DashboardRevenue["previous"]): string | undefined {
  if (!previous) return undefined;
  const days =
    previous.from === previous.to
      ? `em ${formatPlainDate(previous.from)}`
      : `de ${formatPlainDate(previous.from)} a ${formatPlainDate(previous.to)}`;
  const before = `${days} (${formatMoney(previous.total)})`;
  const { changePercent } = previous;
  if (changePercent === undefined) return `Sem faturamento ${days}`;
  if (changePercent === 0) return `Igual ${days}`;
  const size = Math.abs(changePercent).toLocaleString("pt-BR");
  return `${size}% ${changePercent > 0 ? "a mais" : "a menos"} que ${before}`;
}

function Tile({ label, value, hint, href }: { label: string; value: string; hint?: string; href?: string }) {
  return (
    <div className="flex flex-col rounded-lg border bg-card p-4">
      <dt className="text-sm text-muted-foreground">{label}</dt>
      <dd className="mt-1 text-xl font-semibold">{value}</dd>
      {hint && <dd className="mt-1 text-sm text-muted-foreground">{hint}</dd>}
      {href && (
        <dd className="mt-auto pt-2">
          <Link href={href} className="text-sm font-medium text-primary underline underline-offset-4">
            Ver detalhes<span className="sr-only"> de {label}</span>
          </Link>
        </dd>
      )}
    </div>
  );
}

type Row = { key: string; label: string; size: number; value: string; detail?: string };

function appointmentRows({ appointments }: Dashboard): Row[] {
  if (appointments.total === 0) return [];
  const rows: [string, number][] = [
    ["Pendentes", appointments.pending],
    ["Confirmados", appointments.confirmed],
    ["Em atendimento", appointments.inProgress],
    ["Concluídos", appointments.completed],
    ["Cancelados", appointments.cancelled],
    ["Faltas", appointments.noShow],
  ];
  return rows.map(([label, size]) => ({ key: label, label, size, value: size.toLocaleString("pt-BR") }));
}

/** O valor vem sempre escrito, então a barra é só um apoio visual. */
function Ranking({ title, empty, rows }: { title: string; empty: string; rows: Row[] }) {
  const largest = Math.max(...rows.map(({ size }) => size), 1);
  return (
    <section aria-label={title} className="min-w-0">
      <h2 className="mb-3 font-semibold">{title}</h2>
      {rows.length === 0 ? (
        <p className="rounded-lg border bg-card p-4 text-muted-foreground">{empty}</p>
      ) : (
        <ul className="grid gap-4 rounded-lg border bg-card p-4">
          {rows.map(({ key, label, size, value, detail }) => (
            <li key={key}>
              <div className="flex items-baseline justify-between gap-4 text-sm">
                <span className="min-w-0 break-words">{label}</span>
                <span className="shrink-0 font-medium tabular-nums">{value}</span>
              </div>
              <div aria-hidden className="mt-1.5 h-2">
                {size > 0 && (
                  <div className="h-full rounded-r-sm bg-chart" style={{ width: `${(size / largest) * 100}%` }} />
                )}
              </div>
              {detail && <p className="mt-1 text-xs text-muted-foreground">{detail}</p>}
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}

function Finances({ finances }: { finances: NonNullable<Dashboard["finances"]> }) {
  return (
    <section aria-labelledby="finances-title">
      <h2 id="finances-title" className="mb-3 font-semibold">
        Contas e caixa
      </h2>
      <dl className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-4">
        <Tile
          label="Entrou no período"
          value={formatMoney(finances.received)}
          hint={`Saiu ${formatMoney(finances.paid)}`}
          href="/fluxo-de-caixa"
        />
        <Tile
          label="Despesas do período"
          value={formatMoney(finances.expenses)}
          hint={`Falta pagar ${formatMoney(finances.payable)}`}
          href="/despesas"
        />
        <Tile
          label="Contas atrasadas"
          value={formatMoney(finances.overdue)}
          hint="De qualquer período"
          href="/despesas"
        />
        <Tile
          label="A receber"
          value={formatMoney(finances.receivable)}
          hint="Hoje, de clientes e do cartão"
          href="/relatorios/contas-a-receber"
        />
      </dl>
    </section>
  );
}
