"use client";

import { listProducts, listSuppliers, registerStockEntry, type UnitSummary } from "@agendamento-estetica/api-client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Plus, X } from "lucide-react";
import { useState } from "react";
import { toast } from "sonner";
import { FormError, SelectField, text, TextField } from "@/components/form";
import { LoadError } from "@/components/page";
import { useSession } from "@/components/session-provider";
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
import { can } from "@/lib/access";
import { MONEY_INPUT, parseMoney } from "@/lib/format";
import { everyPage } from "@/lib/pages";
import { parseQuantity, QUANTITY_INPUT, QUANTITY_LABELS } from "@/lib/stock";

const NONE = "NONE";
const MAX_ROWS = 50;

export function EntryDialog({
  unit,
  productId,
  onClose,
}: {
  unit: UnitSummary;
  productId?: string;
  onClose: () => void;
}) {
  const { profile } = useSession();
  const queryClient = useQueryClient();
  const [requestId] = useState(() => crypto.randomUUID());
  const [rows, setRows] = useState<{ key: number; productId?: string }[]>([{ key: 0, productId }]);
  const seesSuppliers = can(profile, "payable:manage");
  const choices = useQuery({
    queryKey: ["stock", "entry-choices", seesSuppliers],
    queryFn: async () => {
      const [products, suppliers] = await Promise.all([
        everyPage((page) => listProducts({ query: { active: true, page, size: 100 }, throwOnError: true })),
        seesSuppliers
          ? everyPage((page) => listSuppliers({ query: { active: true, page, size: 100 }, throwOnError: true }))
          : [],
      ]);
      return { products, suppliers };
    },
  });
  const mutation = useMutation({
    mutationFn: (form: FormData) => {
      const supplierId = text(form, "supplierId");
      return registerStockEntry({
        body: {
          requestId,
          unitId: unit.id,
          supplierId: supplierId && supplierId !== NONE ? supplierId : undefined,
          document: text(form, "document") || undefined,
          items: rows.map(({ key }) => ({
            productId: text(form, `product-${key}`),
            quantity: parseQuantity(text(form, `quantity-${key}`)) ?? 0,
            cost: parseMoney(text(form, `cost-${key}`)) ?? 0,
            lotCode: text(form, `lot-${key}`) || undefined,
            expiresOn: text(form, `expires-${key}`) || undefined,
          })),
        },
        throwOnError: true,
      });
    },
    onSuccess: () => {
      toast.success("Entrada registrada");
      onClose();
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["stock"] }),
  });

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>Registrar entrada</DialogTitle>
          <DialogDescription>
            Em {unit.name}. A conta a pagar da compra é registrada separadamente, em Contas a pagar.
          </DialogDescription>
        </DialogHeader>
        {choices.isError ? (
          <LoadError error={choices.error} onRetry={() => choices.refetch()} />
        ) : !choices.data ? (
          <Skeleton className="h-64 w-full" />
        ) : choices.data.products.length === 0 ? (
          <p className="text-muted-foreground">Nenhum produto ativo. Cadastre um em Produtos.</p>
        ) : (
        <form
          method="post"
          autoComplete="off"
          className="grid grid-cols-1 gap-4"
          onSubmit={(event) => {
            event.preventDefault();
            mutation.mutate(new FormData(event.currentTarget));
          }}
        >
          {seesSuppliers && (
            <SelectField
              label="Fornecedor"
              name="supplierId"
              defaultValue={NONE}
              options={[
                { value: NONE, label: "Não informado" },
                ...choices.data.suppliers.map(({ id, name }) => ({ value: id, label: name })),
              ]}
              error={mutation.error}
            />
          )}
          <TextField label="Nota ou pedido (opcional)" name="document" maxLength={60} error={mutation.error} />
          {rows.map((row, index) => {
            const product = choices.data.products.find(({ id }) => id === row.productId);
            return (
              <fieldset key={row.key} className="grid min-w-0 grid-cols-1 gap-3 rounded-md border p-3 sm:grid-cols-2">
                <legend className="px-1 text-sm font-medium">Produto {index + 1}</legend>
                <SelectField
                  className="sm:col-span-2"
                  label="Produto"
                  name={`product-${row.key}`}
                  placeholder="Escolha"
                  required
                  defaultValue={row.productId}
                  onValueChange={(chosen) =>
                    setRows(rows.map((other) => (other.key === row.key ? { ...other, productId: chosen } : other)))
                  }
                  options={choices.data.products.map(({ id, name }) => ({ value: id, label: name }))}
                />
                <TextField
                  label={product ? QUANTITY_LABELS[product.measure] : "Quantidade"}
                  name={`quantity-${row.key}`}
                  {...QUANTITY_INPUT}
                  required
                />
                <TextField label="Valor pago por tudo, em reais" name={`cost-${row.key}`} {...MONEY_INPUT} required />
                {product?.tracksLots && (
                  <>
                    <TextField label="Validade" name={`expires-${row.key}`} type="date" required />
                    <TextField label="Lote (opcional)" name={`lot-${row.key}`} maxLength={60} />
                  </>
                )}
                {rows.length > 1 && (
                  <Button
                    type="button"
                    variant="ghost"
                    size="sm"
                    className="justify-self-start"
                    onClick={() => setRows(rows.filter(({ key }) => key !== row.key))}
                  >
                    <X /> Tirar <span className="sr-only">o produto {index + 1}</span>
                  </Button>
                )}
              </fieldset>
            );
          })}
          {rows.length < MAX_ROWS && (
            <Button
              type="button"
              variant="outline"
              size="sm"
              className="justify-self-start"
              onClick={() => setRows([...rows, { key: Math.max(...rows.map(({ key }) => key)) + 1 }])}
            >
              <Plus /> Incluir outro produto
            </Button>
          )}
          <FormError error={mutation.error} />
          <DialogFooter>
            <Button type="button" variant="outline" onClick={onClose}>
              Cancelar
            </Button>
            <Button type="submit" disabled={mutation.isPending}>
              Registrar entrada
            </Button>
          </DialogFooter>
        </form>
        )}
      </DialogContent>
    </Dialog>
  );
}
