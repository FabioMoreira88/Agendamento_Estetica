"use client";

import { registerStockExit, type StockItem, type UnitSummary } from "@agendamento-estetica/api-client";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { toast } from "sonner";
import { FormError, SelectField, text, TextAreaField, TextField } from "@/components/form";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { STOCK_KIND_LABELS, type StockOperationKind } from "@/lib/labels";
import { formatQuantity, parseQuantity, QUANTITY_INPUT, QUANTITY_LABELS, stockParts } from "@/lib/stock";

const KINDS: StockOperationKind[] = ["LOSS", "INTERNAL_USE", "RETURN"];
const WITHOUT_LOT = "NONE";

export function ExitDialog({ unit, item, onClose }: { unit: UnitSummary; item: StockItem; onClose: () => void }) {
  const queryClient = useQueryClient();
  const [requestId] = useState(() => crypto.randomUUID());
  const { product } = item;
  const parts = stockParts(item).filter(({ quantity }) => quantity > 0);
  const mutation = useMutation({
    mutationFn: (form: FormData) => {
      const lotId = parts.length === 1 ? parts[0]!.lotId : text(form, "lotId");
      return registerStockExit({
        body: {
          requestId,
          unitId: unit.id,
          productId: product.id,
          lotId: lotId === WITHOUT_LOT ? undefined : lotId,
          kind: text(form, "kind") as StockOperationKind,
          quantity: parseQuantity(text(form, "quantity")) ?? 0,
          reason: text(form, "reason"),
        },
        throwOnError: true,
      });
    },
    onSuccess: () => {
      toast.success("Saída registrada");
      onClose();
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["stock"] }),
  });

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>Registrar saída</DialogTitle>
          <DialogDescription>
            O que os serviços usam já sai sozinho. Registre aqui só o que saiu por outro motivo.
          </DialogDescription>
        </DialogHeader>
        <form
          method="post"
          autoComplete="off"
          className="grid grid-cols-1 gap-4"
          onSubmit={(event) => {
            event.preventDefault();
            mutation.mutate(new FormData(event.currentTarget));
          }}
        >
          <SelectField
            label="Tipo"
            name="kind"
            defaultValue="LOSS"
            options={KINDS.map((kind) => ({ value: kind, label: STOCK_KIND_LABELS[kind] }))}
            error={mutation.error}
          />
          {parts.length > 1 ? (
            <SelectField
              label="De onde saiu"
              name="lotId"
              placeholder="Escolha"
              required
              options={parts.map(({ lotId, label, quantity }) => ({
                value: lotId ?? WITHOUT_LOT,
                label: `${label} (${formatQuantity(quantity, product.measure)})`,
              }))}
              error={mutation.error}
            />
          ) : (
            parts[0] && (
              <p className="text-sm">
                {parts[0].label}: {formatQuantity(parts[0].quantity, product.measure)}
              </p>
            )
          )}
          <TextField
            label={QUANTITY_LABELS[product.measure]}
            name="quantity"
            {...QUANTITY_INPUT}
            required
            error={mutation.error}
          />
          <TextAreaField label="Motivo" name="reason" maxLength={300} required error={mutation.error} />
          <FormError error={mutation.error} />
          <DialogFooter>
            <Button type="button" variant="outline" onClick={onClose}>
              Cancelar
            </Button>
            <Button type="submit" disabled={mutation.isPending}>
              Registrar saída
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
