"use client";

import { payPayable, type Payable } from "@agendamento-estetica/api-client";
import { useMutation, useQueryClient } from "@tanstack/react-query";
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
import { todayIn } from "@/lib/card";
import { formatPlainDate, MONEY_INPUT, parseMoney, toMoneyInput } from "@/lib/format";
import { PAYABLE_METHOD_LABELS, type PayableMethod } from "@/lib/labels";

export function PayDialog({ payable, onClose }: { payable: Payable; onClose: () => void }) {
  const queryClient = useQueryClient();
  const today = todayIn(payable.unit.timeZone);
  const mutation = useMutation({
    mutationFn: (form: FormData) =>
      payPayable({
        path: { id: payable.id },
        body: {
          method: text(form, "method") as PayableMethod,
          amount: parseMoney(text(form, "amount")) ?? 0,
          paidOn: text(form, "paidOn"),
        },
        throwOnError: true,
      }),
    onSuccess: () => {
      toast.success("Pagamento registrado");
      onClose();
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["payables"] }),
  });

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>Pagar {payable.description}</DialogTitle>
          <DialogDescription>
            Vence em {formatPlainDate(payable.dueOn)}. O sistema só registra o pagamento, feito no banco ou no caixa.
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
            hint="Se o dinheiro sair do caixa, faça também uma sangria."
            options={Object.entries(PAYABLE_METHOD_LABELS).map(([value, label]) => ({ value, label }))}
            error={mutation.error}
          />
          <div className="grid items-start gap-4 sm:grid-cols-2">
            <TextField
              label="Valor pago em reais"
              name="amount"
              {...MONEY_INPUT}
              hint="Mude se houve juros ou desconto."
              defaultValue={toMoneyInput(payable.amount)}
              required
              error={mutation.error}
            />
            <TextField
              label="Dia do pagamento"
              name="paidOn"
              type="date"
              max={today}
              defaultValue={today}
              required
              error={mutation.error}
            />
          </div>
          <FormError error={mutation.error} />
          <DialogFooter>
            <Button type="button" variant="outline" onClick={onClose}>
              Voltar
            </Button>
            <Button type="submit" disabled={mutation.isPending}>
              Registrar pagamento
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
