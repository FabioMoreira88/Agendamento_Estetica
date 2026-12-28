"use client";

import { getStockItem, type StockItem, type UnitSummary } from "@agendamento-estetica/api-client";
import { useQuery } from "@tanstack/react-query";
import { Plus } from "lucide-react";
import { useParams } from "next/navigation";
import { useState } from "react";
import { BackLink } from "@/components/back-link";
import { LoadError, PageHeader, RequirePermission } from "@/components/page";
import { useSession } from "@/components/session-provider";
import { StockAlerts } from "@/components/stock-alerts";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { formatMoney } from "@/lib/format";
import { formatQuantity, stockParts } from "@/lib/stock";
import { EntryDialog } from "../../entry-dialog";
import { MovementList } from "../../movement-list";
import { ExitDialog } from "./exit-dialog";
import { MinimumDialog } from "./minimum-dialog";

export default function StockItemPage() {
  const { unidade, id } = useParams<{ unidade: string; id: string }>();
  const { profile } = useSession();
  const unit = profile.units.find((candidate) => candidate.id === unidade);
  return (
    <RequirePermission permission="stock:manage">
      <BackLink href="/estoque">Estoque</BackLink>
      {unit ? <Details unit={unit} productId={id} /> : <p>Unidade não encontrada.</p>}
    </RequirePermission>
  );
}

function Details({ unit, productId }: { unit: UnitSummary; productId: string }) {
  const stock = useQuery({
    queryKey: ["stock", "item", unit.id, productId],
    queryFn: async () =>
      (await getStockItem({ path: { productId }, query: { unitId: unit.id }, throwOnError: true })).data,
    staleTime: 0,
  });
  if (stock.isError) return <LoadError error={stock.error} onRetry={() => stock.refetch()} />;
  if (!stock.data) return <Skeleton className="h-64 w-full" />;
  return <Content unit={unit} item={stock.data} />;
}

function Content({ unit, item }: { unit: UnitSummary; item: StockItem }) {
  const [open, setOpen] = useState<"entry" | "exit" | "minimum">();
  const { product } = item;
  const close = () => setOpen(undefined);
  const expired = new Set(item.lots.filter((lot) => lot.expired).map((lot) => lot.id));

  return (
    <>
      <PageHeader title={product.name} description={`${product.category.name}, em ${unit.name}`}>
        <div className="flex flex-wrap gap-1">
          <StockAlerts alerts={item.alerts} />
        </div>
      </PageHeader>
      <div className="mb-6 flex flex-wrap gap-2">
        {product.active && (
          <>
            <Button onClick={() => setOpen("entry")}>
              <Plus /> Registrar entrada
            </Button>
            {stockParts(item).some(({ quantity }) => quantity > 0) && (
              <Button variant="outline" onClick={() => setOpen("exit")}>
                Registrar saída
              </Button>
            )}
            <Button variant="outline" onClick={() => setOpen("minimum")}>
              Estoque mínimo
            </Button>
          </>
        )}
      </div>
      <section aria-labelledby="saldo" className="mb-6 rounded-lg border bg-card p-6">
        <h2 id="saldo" className="mb-4 font-semibold">
          Saldo
        </h2>
        <dl className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <Fact label="Quantidade">{formatQuantity(item.quantity, product.measure)}</Fact>
          <Fact label="Mínimo">{item.minimum > 0 ? formatQuantity(item.minimum, product.measure) : "Sem aviso"}</Fact>
          <Fact label="Custo médio">
            {item.averageCost.toLocaleString("pt-BR", {
              style: "currency",
              currency: "BRL",
              maximumFractionDigits: 4,
            })}
          </Fact>
          <Fact label="Valor">{formatMoney(item.value)}</Fact>
        </dl>
        {item.quantity < 0 && (
          <p className="mt-4 text-sm">
            Os atendimentos usaram mais do que havia registrado. Registre a entrada que falta ou faça um inventário.
          </p>
        )}
        {item.lots.length > 0 && (
          <ul className="mt-6 divide-y border-t">
            {stockParts(item).map((part) => (
              <li key={part.lotId ?? ""} className="flex justify-between gap-4 py-3 last:pb-0">
                <span className="flex flex-wrap items-center gap-2 break-words">
                  {part.label}
                  {part.lotId && expired.has(part.lotId) && <Badge variant="destructive">Vencido</Badge>}
                </span>
                <span className="whitespace-nowrap tabular-nums">{formatQuantity(part.quantity, product.measure)}</span>
              </li>
            ))}
          </ul>
        )}
      </section>
      <h2 className="mb-4 font-semibold">Movimentações</h2>
      <MovementList query={{ unitId: unit.id, productId: product.id }} showProduct={false} />
      {open === "entry" && <EntryDialog unit={unit} productId={product.id} onClose={close} />}
      {open === "exit" && <ExitDialog unit={unit} item={item} onClose={close} />}
      {open === "minimum" && <MinimumDialog unit={unit} item={item} onClose={close} />}
    </>
  );
}

function Fact({ label, children }: { label: string; children: React.ReactNode }) {
  return (
    <div>
      <dt className="text-sm text-muted-foreground">{label}</dt>
      <dd className="break-words tabular-nums">{children}</dd>
    </div>
  );
}
