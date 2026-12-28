"use client";

import { listStock, registerStockCount, type UnitSummary } from "@agendamento-estetica/api-client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { toast } from "sonner";
import { BackLink } from "@/components/back-link";
import { FormError, text, TextField } from "@/components/form";
import { LoadError, PageHeader, RequirePermission } from "@/components/page";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Skeleton } from "@/components/ui/skeleton";
import { UnitPicker, useOneUnit } from "@/components/unit-picker";
import { everyPage } from "@/lib/pages";
import { formatQuantity, parseQuantity, QUANTITY_INPUT, stockParts } from "@/lib/stock";

export default function CountPage() {
  return (
    <RequirePermission permission="stock:manage">
      <BackLink href="/estoque">Estoque</BackLink>
      <Count />
    </RequirePermission>
  );
}

function Count() {
  const choice = useOneUnit("stock:manage");
  return (
    <>
      <PageHeader
        title="Inventário"
        description="Digite o que contou na prateleira. O que ficar em branco não muda, então dá para contar aos poucos."
      />
      <div className="mb-4">
        <UnitPicker {...choice} />
      </div>
      {choice.unit && <CountForm key={choice.unit.id} unit={choice.unit} />}
    </>
  );
}

function CountForm({ unit }: { unit: UnitSummary }) {
  const router = useRouter();
  const queryClient = useQueryClient();
  const [requestId] = useState(() => crypto.randomUUID());
  const stock = useQuery({
    queryKey: ["stock", "count", unit.id],
    queryFn: () => everyPage((page) => listStock({ query: { unitId: unit.id, page, size: 100 }, throwOnError: true })),
    staleTime: 0,
    // Os números não podem mudar sozinhos enquanto a pessoa conta.
    refetchOnWindowFocus: false,
    refetchOnReconnect: false,
  });
  const parts = stock.data?.flatMap((item) =>
    stockParts(item).map((part) => ({ ...part, product: item.product, field: part.lotId ?? item.product.id })),
  );
  const mutation = useMutation({
    mutationFn: (form: FormData) => {
      const items = (parts ?? []).flatMap(({ field, product, lotId, quantity }) => {
        const counted = parseQuantity(text(form, field));
        return counted === undefined ? [] : [{ productId: product.id, lotId, expected: quantity, counted }];
      });
      return registerStockCount({
        body: { requestId, unitId: unit.id, reason: text(form, "reason"), items },
        throwOnError: true,
      });
    },
    onSuccess: () => {
      toast.success("Inventário registrado");
      router.push("/estoque");
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["stock"] }),
  });
  const [empty, setEmpty] = useState(false);

  if (stock.isError) return <LoadError error={stock.error} onRetry={() => stock.refetch()} />;
  if (!parts || !stock.isFetchedAfterMount) return <Skeleton className="h-64 w-full" />;
  if (parts.length === 0) {
    return <p className="rounded-lg border bg-card p-6 text-muted-foreground">Nenhum produto ativo.</p>;
  }
  return (
    <form
      method="post"
      autoComplete="off"
      className="grid grid-cols-1 gap-4"
      onSubmit={(event) => {
        event.preventDefault();
        const form = new FormData(event.currentTarget);
        const blank = parts.every(({ field }) => !text(form, field));
        setEmpty(blank);
        if (!blank) mutation.mutate(form);
      }}
    >
      <ul className="divide-y rounded-lg border bg-card">
        {parts.map(({ field, product, label, quantity }) => (
          <li key={field} className="flex flex-wrap items-center justify-between gap-x-6 gap-y-2 p-4">
            <div className="min-w-40 grow basis-0">
              <p className="font-medium break-words">{product.name}</p>
              <p className="text-sm break-words text-muted-foreground tabular-nums">
                {label}: {formatQuantity(quantity, product.measure)}
              </p>
            </div>
            <Input
              name={field}
              aria-label={`Contado de ${product.name}, ${label}`}
              placeholder="Contado"
              className="w-32 text-right tabular-nums"
              {...QUANTITY_INPUT}
            />
          </li>
        ))}
      </ul>
      <TextField
        className="max-w-md"
        label="Motivo"
        name="reason"
        maxLength={300}
        required
        defaultValue="Inventário periódico"
        error={mutation.error}
      />
      {empty ? (
        <p role="alert" className="text-sm text-destructive">
          Digite a quantidade de pelo menos um produto.
        </p>
      ) : (
        <FormError error={mutation.error} />
      )}
      <Button type="submit" className="justify-self-start" disabled={mutation.isPending}>
        Registrar inventário
      </Button>
    </form>
  );
}
