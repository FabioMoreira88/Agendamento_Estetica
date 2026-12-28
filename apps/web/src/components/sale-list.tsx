import type { Sale } from "@agendamento-estetica/api-client";
import Link from "next/link";
import { SaleStatusBadge } from "@/components/status-badge";
import { formatInstant, formatMoney } from "@/lib/format";

/** Uma linha por conta, que abre os detalhes. */
export function SaleList({ sales, showClient = true, showUnit }: { sales: Sale[]; showClient?: boolean; showUnit?: boolean }) {
  return (
    <ul className="divide-y rounded-lg border bg-card">
      {sales.map((sale) => {
        const when = formatInstant(sale.openedAt, sale.unit.timeZone);
        return (
          <li key={sale.id}>
            <Link
              href={`/contas/${sale.id}`}
              className="flex flex-wrap items-start justify-between gap-x-6 gap-y-2 p-4 outline-none hover:bg-accent/60 focus-visible:ring-[3px] focus-visible:ring-ring/50"
            >
              <span className="min-w-40 grow basis-0">
                <span className="block font-medium">{showClient ? sale.client.name : when}</span>
                {showClient && <span className="block text-sm text-muted-foreground tabular-nums">{when}</span>}
                {sale.packageId && <span className="block text-sm text-muted-foreground">Pacote</span>}
                {showUnit && <span className="block text-sm text-muted-foreground">{sale.unit.name}</span>}
              </span>
              <span className="text-right tabular-nums">
                <span className="block font-medium">{formatMoney(sale.total)}</span>
                {sale.status === "PARTIAL" && (
                  <span className="block text-sm text-muted-foreground">Faltam {formatMoney(sale.balance)}</span>
                )}
              </span>
              <span className="sm:w-28 sm:text-right">
                <SaleStatusBadge status={sale.status} />
              </span>
            </Link>
          </li>
        );
      })}
    </ul>
  );
}
