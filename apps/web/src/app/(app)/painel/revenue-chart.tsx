"use client";

import type { DashboardRevenue } from "@agendamento-estetica/api-client";
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";
import { Button } from "@/components/ui/button";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { pointLabel, type Interval } from "@/lib/dashboard";
import { formatMoney } from "@/lib/format";

const INTERVALS: Interval[] = ["DAY", "WEEK", "MONTH"];
const INTERVAL_LABELS: Record<Interval, string> = { DAY: "Por dia", WEEK: "Por semana", MONTH: "Por mês" };
const AXIS = new Intl.NumberFormat("pt-BR", { notation: "compact", maximumFractionDigits: 1 });

export function RevenueChart({
  revenue: { points, interval },
  intervals,
  onInterval,
}: {
  revenue: DashboardRevenue;
  intervals: Interval[];
  onInterval: (interval: Interval) => void;
}) {
  const data = points.map((point) => ({ label: pointLabel(point, interval), revenue: point.revenue }));
  return (
    <section aria-labelledby="revenue-title" className="min-w-0 rounded-lg border bg-card p-4">
      <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
        <h2 id="revenue-title" className="font-semibold">
          Faturamento, em reais
        </h2>
        <div className="flex flex-wrap gap-2">
          {INTERVALS.filter((option) => intervals.includes(option)).map((option) => (
            <Button
              key={option}
              variant="outline"
              size="sm"
              aria-pressed={option === interval}
              className="aria-pressed:bg-accent"
              onClick={() => onInterval(option)}
            >
              {INTERVAL_LABELS[option]}
            </Button>
          ))}
        </div>
      </div>
      <div className="h-64 text-xs">
        <ResponsiveContainer width="100%" height="100%">
          <BarChart data={data} title="Faturamento do período" margin={{ top: 8, right: 8, bottom: 0, left: 0 }}>
            <CartesianGrid vertical={false} stroke="var(--border)" />
            <XAxis
              dataKey="label"
              tickLine={false}
              axisLine={{ stroke: "var(--border)" }}
              tick={{ fill: "var(--muted-foreground)" }}
              minTickGap={16}
            />
            <YAxis
              width={56}
              tickLine={false}
              axisLine={false}
              tick={{ fill: "var(--muted-foreground)" }}
              tickFormatter={(value: number) => AXIS.format(value)}
            />
            <Tooltip cursor={{ fill: "var(--accent)", stroke: "none" }} content={<ChartTooltip />} isAnimationActive={false} />
            <Bar
              dataKey="revenue"
              fill="var(--chart)"
              maxBarSize={24}
              radius={[4, 4, 0, 0]}
              isAnimationActive={false}
            />
          </BarChart>
        </ResponsiveContainer>
      </div>
      <details className="mt-3 text-sm">
        <summary className="w-fit cursor-pointer rounded-sm text-muted-foreground outline-none hover:text-foreground focus-visible:ring-[3px] focus-visible:ring-ring/50">
          Ver em tabela
        </summary>
        <div className="mt-2 max-h-80 overflow-y-auto">
          <Table aria-label="Faturamento">
            <TableHeader>
              <TableRow>
                <TableHead>Período</TableHead>
                <TableHead className="text-right">Faturamento</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {data.map(({ label, revenue }) => (
                <TableRow key={label}>
                  <TableCell>{label}</TableCell>
                  <TableCell className="text-right tabular-nums">{formatMoney(revenue)}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </div>
      </details>
    </section>
  );
}

/** O Recharts preenche estes valores. */
function ChartTooltip({
  active,
  label,
  payload,
}: {
  active?: boolean;
  label?: string;
  payload?: { value?: number }[];
}) {
  const value = payload?.[0]?.value;
  if (!active || value === undefined) return null;
  return (
    <div className="rounded-md border bg-popover px-3 py-2 shadow-md">
      <p className="text-sm font-semibold">{formatMoney(value)}</p>
      <p className="text-muted-foreground">{label}</p>
    </div>
  );
}
