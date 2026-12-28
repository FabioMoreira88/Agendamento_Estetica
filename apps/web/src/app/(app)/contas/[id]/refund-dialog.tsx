"use client";

import { refundPayment, type Payment, type Sale } from "@agendamento-estetica/api-client";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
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
import { describePayment } from "@/lib/sales";

export function RefundDialog({ sale, payment, onClose }: { sale: Sale; payment: Payment; onClose: () => void }) {
  const queryClient = useQueryClient();
  const returnsAsCredit = payment.method === "DEPOSIT" || payment.method === "CLIENT_CREDIT";
  // O mesmo código em cada tentativa deste diálogo impede o estorno em dobro.
  const [requestId] = useState(() => crypto.randomUUID());
  const mutation = useMutation({
    mutationFn: (form: FormData) =>
      refundPayment({
        path: { id: sale.id, paymentId: payment.id },
        body: { requestId, amount: parseMoney(text(form, "amount")) ?? 0, reason: text(form, "reason") },
        throwOnError: true,
      }),
    onSuccess: () => {
      toast.success("Estorno registrado");
      onClose();
    },
    onSettled: () => {
      void queryClient.invalidateQueries({ queryKey: ["credit"] });
      return queryClient.invalidateQueries({ queryKey: ["sales"] });
    },
  });

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>
            Estornar {formatMoney(payment.amount)} em {describePayment(payment)}?
          </DialogTitle>
          <DialogDescription>
            {returnsAsCredit
              ? "O valor volta para o crédito do cliente. "
              : "O sistema só registra o estorno. Devolva o dinheiro ou cancele a venda na maquininha. "}
            A conta volta a ficar em aberto nesse valor, e o registro não pode ser desfeito.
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
            label="Valor em reais"
            name="amount"
            {...MONEY_INPUT}
            defaultValue={toMoneyInput(payment.refundable)}
            required
            error={mutation.error}
          />
          <TextAreaField
            label="Motivo"
            name="reason"
            hint="Fica no histórico da conta. Não escreva dados de saúde."
            maxLength={300}
            required
            error={mutation.error}
          />
          <FormError error={mutation.error} />
          <DialogFooter>
            <Button type="button" variant="outline" onClick={onClose}>
              Voltar
            </Button>
            <Button type="submit" disabled={mutation.isPending}>
              Estornar
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
