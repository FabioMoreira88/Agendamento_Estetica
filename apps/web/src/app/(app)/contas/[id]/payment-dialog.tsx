"use client";

import { registerPayment, type Sale } from "@agendamento-estetica/api-client";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { toast } from "sonner";
import { FormError, SelectField, text, TextField } from "@/components/form";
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
import { PAYMENT_METHOD_LABELS, PAYMENT_METHODS, type PaymentMethod } from "@/lib/labels";

const INSTALLMENTS = Array.from({ length: 12 }, (_, index) => ({
  value: String(index + 1),
  label: index === 0 ? "À vista" : `${index + 1} vezes`,
}));

export function PaymentDialog({ sale, onClose }: { sale: Sale; onClose: () => void }) {
  const queryClient = useQueryClient();
  // O mesmo código em cada tentativa deste diálogo impede o registro em dobro.
  const [requestId] = useState(() => crypto.randomUUID());
  const [method, setMethod] = useState<PaymentMethod>();
  const mutation = useMutation({
    mutationFn: (form: FormData) =>
      registerPayment({
        path: { id: sale.id },
        body: {
          requestId,
          method: text(form, "method") as PaymentMethod,
          amount: parseMoney(text(form, "amount")) ?? 0,
          installments: Number(text(form, "installments")) || undefined,
          authorizationCode: text(form, "authorizationCode") || undefined,
        },
        throwOnError: true,
      }),
    onSuccess: () => {
      toast.success("Pagamento registrado");
      onClose();
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["sales"] }),
  });

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>Registrar pagamento</DialogTitle>
          <DialogDescription>
            Faltam {formatMoney(sale.balance)}. Se o cliente usar mais de uma forma, registre uma de cada vez.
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
          <SelectField
            label="Forma de pagamento"
            name="method"
            placeholder="Escolha"
            required
            options={PAYMENT_METHODS.map((value) => ({ value, label: PAYMENT_METHOD_LABELS[value] }))}
            onValueChange={(value) => setMethod(value as PaymentMethod)}
            error={mutation.error}
          />
          {method === "CREDIT_CARD" && (
            <SelectField
              label="Parcelas"
              name="installments"
              defaultValue="1"
              options={INSTALLMENTS}
              error={mutation.error}
            />
          )}
          <TextField
            label="Valor em reais"
            name="amount"
            {...MONEY_INPUT}
            defaultValue={toMoneyInput(sale.balance)}
            required
            error={mutation.error}
          />
          {method && method !== "CASH" && (
            <TextField
              label="Código do comprovante"
              name="authorizationCode"
              hint="Opcional, ajuda a conferir com o extrato. Nunca informe o número do cartão."
              maxLength={40}
              error={mutation.error}
            />
          )}
          <FormError error={mutation.error} />
          <DialogFooter>
            <Button type="button" variant="outline" onClick={onClose}>
              Voltar
            </Button>
            <Button type="submit" disabled={mutation.isPending}>
              Registrar
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
