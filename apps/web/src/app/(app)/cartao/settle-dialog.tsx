"use client";

import { settleCardReceivables, type CardReceivable } from "@agendamento-estetica/api-client";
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
import { sumNet, todayIn } from "@/lib/card";
import { formatMoney, MONEY_INPUT, parseMoney } from "@/lib/format";

export function SettleDialog({
  receivables,
  onSettled,
  onClose,
}: {
  receivables: CardReceivable[];
  onSettled: () => void;
  onClose: () => void;
}) {
  const queryClient = useQueryClient();
  const today = todayIn(receivables[0]?.unit.timeZone ?? "America/Sao_Paulo");
  const mutation = useMutation({
    mutationFn: (form: FormData) =>
      settleCardReceivables({
        body: {
          receivableIds: receivables.map(({ id }) => id),
          receivedOn: text(form, "receivedOn"),
          receivedAmount: parseMoney(text(form, "receivedAmount")) ?? 0,
          differenceReason: text(form, "differenceReason") || undefined,
        },
        throwOnError: true,
      }),
    onSuccess: () => {
      toast.success("Depósito conferido");
      onSettled();
      onClose();
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["card"] }),
  });

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>Conferir depósito</DialogTitle>
          <DialogDescription>
            {receivables.length === 1 ? "A parcela escolhida soma" : `As ${receivables.length} parcelas escolhidas somam`}{" "}
            {formatMoney(sumNet(receivables))}. Copie o dia e o valor do extrato do banco.
          </DialogDescription>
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
          <TextField
            label="Dia do depósito"
            name="receivedOn"
            type="date"
            max={today}
            defaultValue={today}
            required
            error={mutation.error}
          />
          <TextField
            label="Valor no extrato em reais"
            name="receivedAmount"
            {...MONEY_INPUT}
            required
            error={mutation.error}
          />
          <TextAreaField
            label="Motivo da diferença"
            name="differenceReason"
            hint="Só quando o valor do extrato não é o esperado."
            maxLength={300}
            error={mutation.error}
          />
          <FormError error={mutation.error} />
          <DialogFooter>
            <Button type="button" variant="outline" onClick={onClose}>
              Voltar
            </Button>
            <Button type="submit" disabled={mutation.isPending}>
              Conferir
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
