"use client";

import { payCommissions, type CommissionTotals } from "@agendamento-estetica/api-client";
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
import { todayIn } from "@/lib/card";
import { formatMoney, formatPlainDate } from "@/lib/format";

export function PayDialog({
  totals,
  until,
  onClose,
}: {
  totals: CommissionTotals;
  until: string;
  onClose: () => void;
}) {
  const queryClient = useQueryClient();
  const { unit, professional, payable } = totals;
  const today = todayIn(unit.timeZone);
  const mutation = useMutation({
    mutationFn: (form: FormData) =>
      payCommissions({
        body: {
          unitId: unit.id,
          professionalId: professional.id,
          until,
          paidOn: text(form, "paidOn"),
          expectedAmount: payable,
          note: text(form, "note") || undefined,
        },
        throwOnError: true,
      }),
    onSuccess: () => {
      toast.success("Pagamento registrado");
      onClose();
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["commissions"] }),
  });

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>Pagar {professional.name}</DialogTitle>
          <DialogDescription>
            {formatMoney(payable)} pelos atendimentos até {formatPlainDate(until)}, em {unit.name}.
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
            label="Dia do pagamento"
            name="paidOn"
            type="date"
            max={today}
            defaultValue={today}
            required
            error={mutation.error}
          />
          <TextAreaField
            label="Observação"
            name="note"
            hint="O sistema só registra o pagamento. Se o dinheiro sair do caixa, faça também uma sangria."
            maxLength={300}
            error={mutation.error}
          />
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
