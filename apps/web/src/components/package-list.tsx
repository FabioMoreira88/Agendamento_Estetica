import type { ClientPackage } from "@agendamento-estetica/api-client";
import Link from "next/link";
import { PackageStatusBadge } from "@/components/status-badge";
import { formatMoney, formatPlainDate } from "@/lib/format";
import { describeRemaining } from "@/lib/packages";

/** Uma linha por pacote, que abre os detalhes. */
export function PackageList({
  packages,
  showClient = true,
  showUnit,
}: {
  packages: ClientPackage[];
  showClient?: boolean;
  showUnit?: boolean;
}) {
  return (
    <ul className="divide-y rounded-lg border bg-card">
      {packages.map((sold) => (
        <li key={sold.id}>
          <Link
            href={`/pacotes/${sold.id}`}
            className="flex flex-wrap items-start justify-between gap-x-6 gap-y-2 p-4 outline-none hover:bg-accent/60 focus-visible:ring-[3px] focus-visible:ring-ring/50"
          >
            <span className="min-w-48 grow basis-0">
              <span className="block font-medium break-words">{showClient ? sold.client.name : sold.name}</span>
              {showClient && <span className="block text-sm break-words">{sold.name}</span>}
              {sold.items.map((item) => (
                <span key={item.serviceId} className="block text-sm break-words text-muted-foreground">
                  {describeRemaining(item)}
                </span>
              ))}
              {showUnit && <span className="block text-sm text-muted-foreground">Vendido em {sold.unit.name}</span>}
            </span>
            <span className="text-sm tabular-nums sm:text-right">
              <span className="block">Validade: {formatPlainDate(sold.expiresOn)}</span>
              {sold.balance > 0 && (
                <span className="block text-muted-foreground">Falta pagar {formatMoney(sold.balance)}</span>
              )}
            </span>
            <span className="sm:w-24 sm:text-right">
              <PackageStatusBadge status={sold.status} />
            </span>
          </Link>
        </li>
      ))}
    </ul>
  );
}
