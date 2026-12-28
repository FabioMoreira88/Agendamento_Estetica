"use client";

import { changeSaleDiscounts, type SaleDetails } from "@agendamento-estetica/api-client";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { FormError, text, TextAreaField, TextField } from "@/components/form";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { formatMoney, MONEY_INPUT, parseMoney, toMoneyInput } from "@/lib/format";

export function DiscountDialog({ details, onClose }: { details: SaleDetails; onClose: () => void }) {
  const { sale, items, discountReason } = details;
  const queryClient = useQueryClient();
  const mutation = useMutation({
    mutationFn: (form: FormData) =>
      changeSaleDiscounts({
        path: { id: sale.id },
        body: {
          version: sale.version,
          discounts: items.map(({ id }) => ({ itemId: id, amount: parseMoney(text(form, id)) ?? 0 })),
          reason: text(form, "reason"),
        },
        throwOnError: true,
      }),
    onSuccess: () => {
      toast.success("Desconto salvo");
      onClose();
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["sales"] }),
  });

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>Desconto</DialogTitle>
          <DialogDescription>Informe quanto descontar de cada serviço, em reais. Vazio fica sem desconto.</DialogDescription>
        </DialogHeader>
        <form
          method="post"
          autoComplete="off"
          className="grid gap-4"
          onSubmit={(event) => {
            event.preventDefault();
            mutation.mutate(new FormData(event.currentTarget));
          }}
        >
          {items.map((item) => (
            <TextField
              key={item.id}
              label={item.description}
              name={item.id}
              hint={`Preço: ${formatMoney(item.price)}`}
              {...MONEY_INPUT}
              defaultValue={item.discount > 0 ? toMoneyInput(item.discount) : ""}
            />
          ))}
          <TextAreaField
            label="Motivo"
            name="reason"
            hint="Obrigatório quando há desconto."
            defaultValue={discountReason}
            maxLength={300}
            error={mutation.error}
          />
          <FormError error={mutation.error} />
          <DialogFooter>
            <Button type="button" variant="outline" onClick={onClose}>
              Voltar
            </Button>
            <Button type="submit" disabled={mutation.isPending}>
              Salvar desconto
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
