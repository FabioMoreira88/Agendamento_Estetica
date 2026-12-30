"use client";

import { getIndicators, type MonthIndicators } from "@agendamento-estetica/api-client";
import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { ChevronLeft, ChevronRight } from "lucide-react";
import { useState } from "react";
import { LoadError, PageHeader, RequirePermission } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { todayIn } from "@/lib/card";
import { formatMoney, formatMonth } from "@/lib/format";
import { shiftMonth } from "@/lib/payable";
import { cn } from "@/lib/utils";

export default function IndicatorsPage() {
  return (
    <RequirePermission permission="cash-flow:manage">
      <Indicators />
    </RequirePermission>
  );
}

function Indicators() {
  const { profile, unit } = useSession();
  const [currentMonth] = useState(() =>
    todayIn((unit ?? profile.units[0])?.timeZone ?? "America/Sao_Paulo").slice(0, 7),
  );
  const [month, setMonth] = useState(currentMonth);
  const indicators = useQuery({
    queryKey: ["indicators", unit?.id, month],
    queryFn: ({ signal }) =>
      Promise.all(
        [month, shiftMonth(month, -1)].map(
          async (each) =>
            (await getIndicators({ query: { unitId: unit?.id, month: each }, signal, throwOnError: true })).data,
        ),
      ),
    placeholderData: keepPreviousData,
    // Muda com quase tudo o que é feito nas outras telas.
    staleTime: 0,
  });

  return (
    <>
      <PageHeader
        title="Indicadores"
        description="O resultado do que foi feito no mês, mesmo que o dinheiro entre ou saia em outro."
      >
        <div className="flex items-center gap-2">
          <Button
            variant="outline"
            size="icon"
            aria-label="Mês anterior"
            onClick={() => setMonth(shiftMonth(month, -1))}
          >
            <ChevronLeft />
          </Button>
          <p aria-live="polite" className="min-w-36 text-center font-medium">
            {formatMonth(`${month}-01`)}
          </p>
          <Button
            variant="outline"
            size="icon"
            aria-label="Próximo mês"
            disabled={month >= currentMonth}
            onClick={() => setMonth(shiftMonth(month, 1))}
          >
            <ChevronRight />
          </Button>
        </div>
      </PageHeader>
      {month === currentMonth && (
        <p className="mb-3 text-sm text-muted-foreground">
          Este mês ainda não terminou, e os valores mudam a cada atendimento e despesa.
        </p>
      )}
      {indicators.isError ? (
        <LoadError error={indicators.error} onRetry={() => indicators.refetch()} />
      ) : !indicators.data ? (
        <Skeleton className="h-96 w-full" />
      ) : (
        <div aria-busy={indicators.isPlaceholderData}>
          <Result months={indicators.data} />
        </div>
      )}
      <p className="mt-4 max-w-prose text-sm text-muted-foreground">
        O lucro é uma estimativa. Impostos e salários só entram se você os registrar em Contas a pagar. O resultado oficial
        é o do seu contador.
      </p>
    </>
  );
}

type Line = {
  label: string;
  hint?: string;
  value: (month: MonthIndicators) => number;
  /** Só nos resultados, que são o destaque da tabela. */
  percent?: (month: MonthIndicators) => number | undefined;
  total?: boolean;
};

const COMMISSIONS: Line = {
  label: "Comissões",
  hint: "Dos serviços feitos no mês, já pagas ou não",
  value: (month) => -month.commissions,
};

const LINES: Line[] = [
  {
    label: "Faturamento bruto",
    hint: "Atendimentos pelo preço cheio, sessões de pacote usadas e sinais retidos",
    value: (month) => month.grossRevenue,
    total: true,
  },
  { label: "Descontos", value: (month) => -month.discounts },
  { label: "Receita líquida", value: (month) => month.netRevenue, total: true },
  {
    label: "Taxas do cartão",
    hint: "Das vendas do mês, mais as diferenças nos depósitos",
    value: (month) => -month.cardFees,
  },
  COMMISSIONS,
  { label: "Despesas variáveis", hint: "Como os produtos", value: (month) => -month.variableExpenses },
  {
    label: "Margem de contribuição",
    hint: "O que sobra para pagar as despesas fixas",
    value: (month) => month.contributionMargin,
    percent: (month) => month.contributionMarginPercent,
    total: true,
  },
  { label: "Despesas fixas", hint: "Como o aluguel", value: (month) => -month.fixedExpenses },
  {
    label: "Lucro operacional estimado",
    value: (month) => month.operatingProfit,
    percent: (month) => month.operatingProfitPercent,
    total: true,
  },
];

function Result({ months }: { months: MonthIndicators[] }) {
  const { profile } = useSession();
  const lines = LINES.filter(
    (line) => line !== COMMISSIONS || profile.commissionsEnabled || months.some(({ commissions }) => commissions !== 0),
  );
  return (
    <div className="rounded-lg border bg-card">
      <Table>
        <TableHeader>
          <TableRow>
            <TableHead>Resultado</TableHead>
            {months.map(({ month }) => (
              <TableHead key={month} className="text-right whitespace-normal">
                {formatMonth(`${month}-01`)}
              </TableHead>
            ))}
          </TableRow>
        </TableHeader>
        <TableBody>
          {lines.map(({ label, hint, value, percent, total }) => (
            <TableRow key={label} className={cn(total && "bg-muted/50 font-semibold")}>
              <TableCell className="whitespace-normal">
                {label}
                {hint && <p className="text-xs font-normal text-muted-foreground">{hint}</p>}
              </TableCell>
              {months.map((month) => {
                const part = percent?.(month);
                return (
                  <TableCell key={month.month} className="text-right tabular-nums">
                    {/* Somar zero evita mostrar -R$ 0,00. */}
                    {formatMoney(value(month) + 0)}
                    {part !== undefined && (
                      <p className="text-xs font-normal text-muted-foreground">
                        {part.toLocaleString("pt-BR")}% da receita
                      </p>
                    )}
                  </TableCell>
                );
              })}
            </TableRow>
          ))}
        </TableBody>
      </Table>
    </div>
  );
}
