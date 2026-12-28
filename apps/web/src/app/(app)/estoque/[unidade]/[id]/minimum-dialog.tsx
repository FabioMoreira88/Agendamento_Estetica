"use client";

import { setStockMinimum, type StockItem, type UnitSummary } from "@agendamento-estetica/api-client";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { FormError, text, TextField } from "@/components/form";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { parseQuantity, QUANTITY_INPUT, QUANTITY_LABELS, toQuantityInput } from "@/lib/stock";

export function MinimumDialog({ unit, item, onClose }: { unit: UnitSummary; item: StockItem; onClose: () => void }) {
  const queryClient = useQueryClient();
  const mutation = useMutation({
    mutationFn: (form: FormData) =>
      setStockMinimum({
        path: { productId: item.product.id },
        body: { unitId: unit.id, minimum: parseQuantity(text(form, "minimum")) ?? 0 },
        throwOnError: true,
      }),
    onSuccess: () => {
      toast.success("Estoque mínimo salvo");
      onClose();
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["stock"] }),
  });

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>Estoque mínimo</DialogTitle>
          <DialogDescription>
            Vale só em {unit.name}. Abaixo dele, o produto aparece com um aviso. Zero desliga o aviso.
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
          <TextField
            label={QUANTITY_LABELS[item.product.measure]}
            name="minimum"
            {...QUANTITY_INPUT}
            required
            defaultValue={toQuantityInput(item.minimum)}
            error={mutation.error}
          />
          <FormError error={mutation.error} />
          <DialogFooter>
            <Button type="button" variant="outline" onClick={onClose}>
              Cancelar
            </Button>
            <Button type="submit" disabled={mutation.isPending}>
              Salvar
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
