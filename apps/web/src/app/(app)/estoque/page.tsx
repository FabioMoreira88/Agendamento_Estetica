"use client";

import { getStockSummary, listStock, type UnitSummary } from "@agendamento-estetica/api-client";
import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { Plus } from "lucide-react";
import Link from "next/link";
import { useDeferredValue, useId, useState } from "react";
import { LoadError, PageHeader, Pagination, RequirePermission } from "@/components/page";
import { StockAlerts } from "@/components/stock-alerts";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Skeleton } from "@/components/ui/skeleton";
import { UnitPicker, useOneUnit } from "@/components/unit-picker";
import { formatMoney } from "@/lib/format";
import { STOCK_ALERT_LABELS, type StockAlert } from "@/lib/labels";
import { formatQuantity } from "@/lib/stock";
import { usePage } from "@/lib/use-page";
import { EntryDialog } from "./entry-dialog";

export default function StockPage() {
  return (
    <RequirePermission permission="stock:manage">
      <Stock />
    </RequirePermission>
  );
}

function Stock() {
  const choice = useOneUnit("stock:manage");
  const [entering, setEntering] = useState(false);
  return (
    <>
      <PageHeader
        title="Estoque"
        description="O saldo de cada unidade. O que os serviços usam sai sozinho quando o atendimento é concluído."
      >
        <div className="flex flex-wrap gap-2">
          <Button variant="outline" asChild>
            <Link href="/estoque/produtos">Produtos</Link>
          </Button>
          <Button variant="outline" asChild>
            <Link href="/estoque/movimentacoes">Movimentações</Link>
          </Button>
          <Button variant="outline" asChild>
            <Link href="/estoque/inventario">Inventário</Link>
          </Button>
          <Button disabled={!choice.unit} onClick={() => setEntering(true)}>
            <Plus /> Registrar entrada
          </Button>
        </div>
      </PageHeader>
      <div className="mb-4">
        <UnitPicker {...choice} />
      </div>
      {choice.unit ? (
        <Balances unit={choice.unit} />
      ) : (
        <p className="rounded-lg border bg-card p-6 text-muted-foreground">
          Seu perfil não permite controlar o estoque desta unidade.
        </p>
      )}
      {entering && choice.unit && <EntryDialog unit={choice.unit} onClose={() => setEntering(false)} />}
    </>
  );
}

function Balances({ unit }: { unit: UnitSummary }) {
  const id = useId();
  const [search, setSearch] = useState("");
  const [alert, setAlert] = useState<StockAlert>();
  const [page, setPage] = usePage(unit.id);
  const query = { unitId: unit.id, search: useDeferredValue(search.trim()) || undefined, alert };
  const summary = useQuery({
    queryKey: ["stock", "summary", unit.id],
    queryFn: async () => (await getStockSummary({ query: { unitId: unit.id }, throwOnError: true })).data,
    // Muda com os atendimentos concluídos, que ficam em outra tela.
    staleTime: 0,
  });
  const stock = useQuery({
    queryKey: ["stock", "list", query, page],
    queryFn: async ({ signal }) =>
      (await listStock({ query: { ...query, page, size: 20 }, signal, throwOnError: true })).data,
    placeholderData: keepPreviousData,
    staleTime: 0,
  });
  const failed = [summary, stock].find((result) => result.isError);
  if (failed) return <LoadError error={failed.error} onRetry={() => failed.refetch()} />;
  if (!summary.data || !stock.data) return <Skeleton className="h-64 w-full" />;
  const counts: Record<StockAlert, number> = {
    NEGATIVE: summary.data.negative,
    BELOW_MINIMUM: summary.data.belowMinimum,
    EXPIRING: summary.data.expiring,
  };

  return (
    <>
      <div className="mb-4 grid grid-cols-2 gap-3 lg:grid-cols-4">
        <div className="rounded-lg border bg-card p-4">
          <p className="text-sm text-muted-foreground">Valor do estoque</p>
          <p className="text-xl font-semibold tabular-nums">{formatMoney(summary.data.value)}</p>
        </div>
        {(Object.keys(counts) as StockAlert[]).map((candidate) => (
          <button
            key={candidate}
            type="button"
            aria-pressed={alert === candidate}
            className="rounded-lg border bg-card p-4 text-left outline-none hover:bg-accent/60 focus-visible:ring-[3px] focus-visible:ring-ring/50 aria-pressed:border-primary aria-pressed:bg-accent"
            onClick={() => {
              setAlert(alert === candidate ? undefined : candidate);
              setPage(0);
            }}
          >
            <span className="block text-sm text-muted-foreground">{STOCK_ALERT_LABELS[candidate]}</span>
            <span className="block text-xl font-semibold tabular-nums">{counts[candidate]}</span>
          </button>
        ))}
      </div>
      <Label htmlFor={id} className="sr-only">
        Buscar produto
      </Label>
      <Input
        id={id}
        type="search"
        placeholder="Buscar produto"
        className="mb-4 max-w-sm bg-background"
        maxLength={100}
        value={search}
        onChange={(event) => {
          setSearch(event.target.value);
          setPage(0);
        }}
      />
      {stock.data.items.length === 0 ? (
        <p className="rounded-lg border bg-card p-6 text-muted-foreground">
          {search || alert ? "Nenhum produto com estes filtros." : "Nenhum produto cadastrado. Comece por Produtos."}
        </p>
      ) : (
        <div aria-busy={stock.isPlaceholderData}>
          <ul className="divide-y rounded-lg border bg-card">
            {stock.data.items.map((item) => (
              <li key={item.product.id}>
                <Link
                  href={`/estoque/${unit.id}/${item.product.id}`}
                  className="flex flex-wrap items-start justify-between gap-x-6 gap-y-2 p-4 outline-none hover:bg-accent/60 focus-visible:ring-[3px] focus-visible:ring-ring/50"
                >
                  <span className="min-w-48 grow basis-0">
                    <span className="block font-medium break-words">{item.product.name}</span>
                    <span className="block text-sm break-words text-muted-foreground">{item.product.category.name}</span>
                    {item.alerts.length > 0 && (
                      <span className="mt-1 flex flex-wrap gap-1">
                        <StockAlerts alerts={item.alerts} />
                      </span>
                    )}
                  </span>
                  <span className="text-right tabular-nums">
                    <span className="block font-medium">{formatQuantity(item.quantity, item.product.measure)}</span>
                    {item.minimum > 0 && (
                      <span className="block text-sm text-muted-foreground">
                        Mínimo: {formatQuantity(item.minimum, item.product.measure)}
                      </span>
                    )}
                  </span>
                </Link>
              </li>
            ))}
          </ul>
          <Pagination {...stock.data} onChange={setPage} />
        </div>
      )}
    </>
  );
}
