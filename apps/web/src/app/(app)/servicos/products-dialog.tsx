"use client";

import {
  listProducts,
  listServiceProducts,
  replaceServiceProducts,
  type Product,
  type Service,
  type ServiceProduct,
} from "@agendamento-estetica/api-client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Plus, X } from "lucide-react";
import { useState } from "react";
import { toast } from "sonner";
import { FormError, SelectField, text, TextField } from "@/components/form";
import { LoadError } from "@/components/page";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Skeleton } from "@/components/ui/skeleton";
import { everyPage } from "@/lib/pages";
import { parseQuantity, QUANTITY_INPUT, QUANTITY_LABELS, toQuantityInput } from "@/lib/stock";

const MAX_ROWS = 30;

/** Produtos que saem do estoque quando o serviço é concluído. */
export function ProductsDialog({ service, onClose }: { service: Service; onClose: () => void }) {
  const choices = useQuery({
    queryKey: ["stock", "service-products", service.id],
    queryFn: async () => {
      const [products, used] = await Promise.all([
        everyPage((page) => listProducts({ query: { active: true, page, size: 100 }, throwOnError: true })),
        listServiceProducts({ path: { id: service.id }, throwOnError: true }),
      ]);
      return { products, used: used.data };
    },
    staleTime: 0,
  });
  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>Produtos usados</DialogTitle>
          <DialogDescription>
            O que sai do estoque a cada {service.name} concluído. A mudança vale para os próximos atendimentos.
          </DialogDescription>
        </DialogHeader>
        {choices.isError ? (
          <LoadError error={choices.error} onRetry={() => choices.refetch()} />
        ) : !choices.data || !choices.isFetchedAfterMount ? (
          <Skeleton className="h-48 w-full" />
        ) : choices.data.products.length === 0 && choices.data.used.length === 0 ? (
          <p className="text-muted-foreground">Nenhum produto ativo. Cadastre os produtos em Estoque.</p>
        ) : (
          <ProductsForm service={service} {...choices.data} onClose={onClose} />
        )}
      </DialogContent>
    </Dialog>
  );
}

type Row = { key: number; productId?: string; quantity?: number };

function ProductsForm({
  service,
  products,
  used,
  onClose,
}: {
  service: Service;
  products: Product[];
  used: ServiceProduct[];
  onClose: () => void;
}) {
  const queryClient = useQueryClient();
  const [rows, setRows] = useState<Row[]>(() =>
    used.map(({ product, quantity }, key) => ({ key, productId: product.id, quantity })),
  );
  // Um produto desativado continua no serviço que já o usava.
  const options = new Map([...products, ...used.map(({ product }) => product)].map((product) => [product.id, product]));
  const mutation = useMutation({
    mutationFn: (form: FormData) =>
      replaceServiceProducts({
        path: { id: service.id },
        body: {
          items: rows.map(({ key }) => ({
            productId: text(form, `product-${key}`),
            quantity: parseQuantity(text(form, `quantity-${key}`)) ?? 0,
          })),
        },
        throwOnError: true,
      }),
    onSuccess: () => {
      toast.success("Produtos salvos");
      onClose();
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["stock"] }),
  });

  return (
    <form
      method="post"
      autoComplete="off"
      className="grid grid-cols-1 gap-4"
      onSubmit={(event) => {
        event.preventDefault();
        mutation.mutate(new FormData(event.currentTarget));
      }}
    >
      {rows.length === 0 && <p className="text-muted-foreground">Este serviço não usa produtos do estoque.</p>}
      {rows.map((row, index) => {
        const product = row.productId ? options.get(row.productId) : undefined;
        return (
          <fieldset key={row.key} className="grid min-w-0 grid-cols-1 gap-3 rounded-md border p-3 sm:grid-cols-2">
            <legend className="px-1 text-sm font-medium">Produto {index + 1}</legend>
            <SelectField
              label="Produto"
              name={`product-${row.key}`}
              placeholder="Escolha"
              required
              defaultValue={row.productId}
              onValueChange={(chosen) =>
                setRows(rows.map((other) => (other.key === row.key ? { ...other, productId: chosen } : other)))
              }
              options={[...options.values()].map(({ id, name }) => ({ value: id, label: name }))}
            />
            <TextField
              label={product ? QUANTITY_LABELS[product.measure] : "Quantidade"}
              name={`quantity-${row.key}`}
              {...QUANTITY_INPUT}
              required
              defaultValue={toQuantityInput(row.quantity)}
            />
            <Button
              type="button"
              variant="ghost"
              size="sm"
              className="justify-self-start"
              onClick={() => setRows(rows.filter(({ key }) => key !== row.key))}
            >
              <X /> Tirar <span className="sr-only">o produto {index + 1}</span>
            </Button>
          </fieldset>
        );
      })}
      {rows.length < MAX_ROWS && (
        <Button
          type="button"
          variant="outline"
          size="sm"
          className="justify-self-start"
          onClick={() => setRows([...rows, { key: Math.max(-1, ...rows.map(({ key }) => key)) + 1 }])}
        >
          <Plus /> Incluir produto
        </Button>
      )}
      <FormError error={mutation.error} />
      <DialogFooter>
        <Button type="button" variant="outline" onClick={onClose}>
          Cancelar
        </Button>
        <Button type="submit" disabled={mutation.isPending}>
          Salvar produtos
        </Button>
      </DialogFooter>
    </form>
  );
}
