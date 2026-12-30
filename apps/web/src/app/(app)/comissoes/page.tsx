"use client";

import {
  applyCommissionRules,
  listCommissions,
  listProfessionals,
  summarizeCommissions,
  type Commission,
  type CommissionTotals,
} from "@agendamento-estetica/api-client";
import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import Link from "next/link";
import { useId, useState } from "react";
import { toast } from "sonner";
import { LoadError, PageHeader, Pagination, RequirePermission } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { Skeleton } from "@/components/ui/skeleton";
import { can, canInUnit, COMMISSIONS } from "@/lib/access";
import { todayIn } from "@/lib/card";
import { describeCalculation } from "@/lib/commission";
import { formatMoney, formatPlainDate } from "@/lib/format";
import { COMMISSION_STATUS_LABELS, type CommissionStatus } from "@/lib/labels";
import { everyPage } from "@/lib/pages";
import { toProblem } from "@/lib/problem";
import { usePage } from "@/lib/use-page";
import { PayDialog } from "./pay-dialog";

export default function CommissionsPage() {
  return (
    <RequirePermission permission={COMMISSIONS}>
      <Commissions />
    </RequirePermission>
  );
}

function Commissions() {
  const { profile } = useSession();
  const manages = can(profile, "commission:manage");
  return (
    <>
      <PageHeader
        title="Comissões"
        description={
          !profile.commissionsEnabled
            ? "A comissão está desligada. Aqui ficam só as que já tinham sido geradas."
            : manages
              ? "Cada serviço concluído gera uma comissão, com a regra que valia no dia."
              : "O que você tem a receber pelos seus atendimentos."
        }
      >
        <div className="flex flex-wrap gap-2">
          <Button variant="outline" asChild>
            <Link href="/comissoes/pagamentos">Pagamentos feitos</Link>
          </Button>
          {manages && profile.commissionsEnabled && (
            <Button variant="outline" asChild>
              <Link href="/comissoes/regras">Regras</Link>
            </Button>
          )}
        </div>
      </PageHeader>
      <OpenTotals />
      <CommissionList manages={manages} />
    </>
  );
}

function OpenTotals() {
  const { profile, unit } = useSession();
  const queryClient = useQueryClient();
  const id = useId();
  const [today] = useState(() => todayIn((unit ?? profile.units[0])?.timeZone ?? "America/Sao_Paulo"));
  const [until, setUntil] = useState(today);
  const [paying, setPaying] = useState<CommissionTotals>();
  const totals = useQuery({
    queryKey: ["commissions", "summary", unit?.id, until],
    queryFn: async () =>
      (await summarizeCommissions({ query: { unitId: unit?.id, until }, throwOnError: true })).data,
    placeholderData: keepPreviousData,
  });
  const apply = useMutation({
    mutationFn: async (unitId: string) =>
      (await applyCommissionRules({ body: { unitId }, throwOnError: true })).data,
    onSuccess: ({ applied, remaining }) => {
      if (applied === 0) toast.error("Nenhuma regra cadastrada vale para estes serviços.");
      else if (remaining > 0) toast.success(`Regras aplicadas. ${remaining} ainda sem regra.`);
      else toast.success("Regras aplicadas");
    },
    onError: (error) => toast.error(toProblem(error).detail),
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["commissions"] }),
  });

  return (
    <section aria-labelledby={`${id}-title`} className="mb-8">
      <div className="mb-3 flex flex-wrap items-end justify-between gap-3">
        <h2 id={`${id}-title`} className="font-semibold">
          Em aberto
        </h2>
        <div>
          <Label htmlFor={`${id}-until`} className="mb-1.5">
            Atendimentos até
          </Label>
          <Input
            id={`${id}-until`}
            type="date"
            className="bg-background"
            max={today}
            value={until}
            onChange={(event) => setUntil(event.target.value || today)}
          />
        </div>
      </div>
      {totals.isError ? (
        <LoadError error={totals.error} onRetry={() => totals.refetch()} />
      ) : !totals.data ? (
        <Skeleton className="h-32 w-full" />
      ) : totals.data.length === 0 ? (
        <p className="rounded-lg border bg-card p-6 text-muted-foreground">Nada em aberto até este dia.</p>
      ) : (
        <ul className="divide-y rounded-lg border bg-card" aria-busy={totals.isPlaceholderData}>
          {totals.data.map((row) => (
            <TotalsRow
              key={row.unit.id + row.professional.id}
              totals={row}
              showUnit={!unit && profile.units.length > 1}
              manages={canInUnit(profile, "commission:manage", row.unit.id)}
              busy={apply.isPending || totals.isPlaceholderData}
              onPay={() => setPaying(row)}
              onApplyRules={() => apply.mutate(row.unit.id)}
            />
          ))}
        </ul>
      )}
      {paying && <PayDialog totals={paying} until={until} onClose={() => setPaying(undefined)} />}
    </section>
  );
}

function TotalsRow({
  totals: { unit, professional, payable, waiting, withoutRule },
  showUnit,
  manages,
  busy,
  onPay,
  onApplyRules,
}: {
  totals: CommissionTotals;
  showUnit: boolean;
  manages: boolean;
  busy: boolean;
  onPay: () => void;
  onApplyRules: () => void;
}) {
  return (
    <li className="flex flex-wrap items-center justify-between gap-x-6 gap-y-3 p-4">
      <div className="min-w-40 grow basis-0">
        <p className="font-medium break-words">{professional.name}</p>
        {showUnit && <p className="text-sm text-muted-foreground">{unit.name}</p>}
        {waiting > 0 && (
          <p className="text-sm text-muted-foreground tabular-nums">
            Mais {formatMoney(waiting)} quando os clientes pagarem
          </p>
        )}
        {payable < 0 && (
          <p className="text-sm text-muted-foreground">Será descontado do próximo pagamento, por um estorno.</p>
        )}
        {withoutRule > 0 && (
          <p className="flex flex-wrap items-center gap-x-2 text-sm">
            {withoutRule === 1 ? "1 serviço sem regra de comissão" : `${withoutRule} serviços sem regra de comissão`}
            {manages && (
              <Button variant="link" size="sm" className="h-auto p-0" disabled={busy} onClick={onApplyRules}>
                Aplicar as regras atuais
              </Button>
            )}
          </p>
        )}
      </div>
      <p className="font-medium tabular-nums">{formatMoney(payable)}</p>
      {manages && (
        <Button
          size="sm"
          disabled={busy || payable <= 0}
          aria-label={`Pagar ${professional.name}`}
          onClick={onPay}
        >
          Pagar
        </Button>
      )}
    </li>
  );
}

const ALL = "ALL";

function CommissionList({ manages }: { manages: boolean }) {
  const { profile, unit } = useSession();
  const id = useId();
  const [filters, setFilters] = useState({ professionalId: ALL, status: ALL, from: "", to: "" });
  const [page, setPage] = usePage(unit?.id);
  const change = (update: Partial<typeof filters>) => {
    setFilters({ ...filters, ...update });
    setPage(0);
  };
  const picksProfessional = manages && can(profile, "professional:read");
  const professionals = useQuery({
    queryKey: ["professionals", "names"],
    queryFn: () => everyPage((page) => listProfessionals({ query: { page, size: 100 }, throwOnError: true })),
    enabled: picksProfessional,
  });
  const query = {
    unitId: unit?.id,
    professionalId: filters.professionalId === ALL ? undefined : filters.professionalId,
    status: filters.status === ALL ? undefined : (filters.status as CommissionStatus),
    from: filters.from || undefined,
    to: filters.to || undefined,
  };
  const commissions = useQuery({
    queryKey: ["commissions", "list", query, page],
    queryFn: async ({ signal }) =>
      (await listCommissions({ query: { ...query, page, size: 20 }, signal, throwOnError: true })).data,
    placeholderData: keepPreviousData,
  });

  return (
    <section aria-labelledby={`${id}-title`}>
      <h2 id={`${id}-title`} className="mb-3 font-semibold">
        Por atendimento
      </h2>
      <div className="mb-4 flex flex-wrap items-end gap-3">
        {picksProfessional && (
          <div>
            <Label htmlFor={`${id}-professional`} className="mb-1.5">
              Profissional
            </Label>
            <Select value={filters.professionalId} onValueChange={(professionalId) => change({ professionalId })}>
              <SelectTrigger id={`${id}-professional`} className="max-w-64 bg-background">
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                <SelectItem value={ALL}>Todos</SelectItem>
                {professionals.data?.map(({ id: professionalId, name }) => (
                  <SelectItem key={professionalId} value={professionalId}>
                    {name}
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>
          </div>
        )}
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
              {Object.entries(COMMISSION_STATUS_LABELS).map(([value, label]) => (
                <SelectItem key={value} value={value}>
                  {label}
                </SelectItem>
              ))}
            </SelectContent>
          </Select>
        </div>
        <div>
          <Label htmlFor={`${id}-from`} className="mb-1.5">
            De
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
      {commissions.isError ? (
        <LoadError error={commissions.error} onRetry={() => commissions.refetch()} />
      ) : !commissions.data ? (
        <Skeleton className="h-64 w-full" />
      ) : commissions.data.items.length === 0 ? (
        <p className="rounded-lg border bg-card p-6 text-muted-foreground">Nenhuma comissão com estes filtros.</p>
      ) : (
        <div aria-busy={commissions.isPlaceholderData}>
          <ul className="divide-y rounded-lg border bg-card">
            {commissions.data.items.map((commission) => (
              <CommissionRow
                key={commission.id}
                commission={commission}
                showProfessional={manages}
                showUnit={!unit && profile.units.length > 1}
              />
            ))}
          </ul>
          <Pagination {...commissions.data} onChange={setPage} />
        </div>
      )}
    </section>
  );
}

function CommissionRow({
  commission,
  showProfessional,
  showUnit,
}: {
  commission: Commission;
  showProfessional: boolean;
  showUnit: boolean;
}) {
  const { status, amount, payable, waiting, paidOut } = commission;
  return (
    <li className="flex flex-wrap items-start justify-between gap-x-6 gap-y-2 p-4">
      <div className="min-w-40 grow basis-0">
        <p className="flex flex-wrap items-center gap-2">
          <Link
            href={`/agenda/${commission.appointmentId}`}
            className="rounded-sm font-medium break-words underline-offset-4 outline-none hover:underline focus-visible:ring-[3px] focus-visible:ring-ring/50"
          >
            {commission.service}
          </Link>
          <Badge variant={status === "NO_RULE" ? "destructive" : status === "SETTLED" ? "secondary" : "outline"}>
            {COMMISSION_STATUS_LABELS[status]}
          </Badge>
        </p>
        <p className="text-sm tabular-nums">
          {formatPlainDate(commission.performedOn)}
          {showProfessional && `, ${commission.professional.name}`}
        </p>
        <p className="text-sm break-words text-muted-foreground tabular-nums">{describeCalculation(commission)}</p>
        {showUnit && <p className="text-sm text-muted-foreground">{commission.unit.name}</p>}
      </div>
      <div className="tabular-nums sm:text-right">
        <p className="font-medium">{formatMoney(amount)}</p>
        {status !== "SETTLED" && paidOut !== 0 && (
          <p className="text-sm text-muted-foreground">Já pago {formatMoney(paidOut)}</p>
        )}
        {payable !== 0 && payable !== amount && (
          <p className="text-sm text-muted-foreground">
            {payable > 0 ? `A pagar ${formatMoney(payable)}` : `A descontar ${formatMoney(-payable)}`}
          </p>
        )}
        {waiting > 0 && waiting !== amount && (
          <p className="text-sm text-muted-foreground">Aguardando {formatMoney(waiting)}</p>
        )}
      </div>
    </li>
  );
}
