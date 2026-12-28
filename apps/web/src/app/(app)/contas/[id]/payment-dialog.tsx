"use client";

import { getClientCredit, registerPayment, type Sale } from "@agendamento-estetica/api-client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { toast } from "sonner";
import { FormError } from "@/components/form";
import { PaymentFields, readPayment, toOptions } from "@/components/payment-fields";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { formatMoney } from "@/lib/format";
import { MONEY_METHODS } from "@/lib/labels";

export function PaymentDialog({ sale, onClose }: { sale: Sale; onClose: () => void }) {
  const queryClient = useQueryClient();
  // O mesmo código em cada tentativa deste diálogo impede o registro em dobro.
  const [requestId] = useState(() => crypto.randomUUID());
  const credit = useQuery({
    queryKey: ["credit", sale.client.id],
    queryFn: async () => (await getClientCredit({ path: { clientId: sale.client.id }, throwOnError: true })).data,
  });
  const balance = credit.data?.balance ?? 0;
  const mutation = useMutation({
    mutationFn: (form: FormData) =>
      registerPayment({ path: { id: sale.id }, body: { requestId, ...readPayment(form) }, throwOnError: true }),
    onSuccess: () => {
      toast.success("Pagamento registrado");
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
          <DialogTitle>Registrar pagamento</DialogTitle>
          <DialogDescription>
            Faltam {formatMoney(sale.balance)}. Se o cliente usar mais de uma forma, registre uma de cada vez.
            {balance > 0 && ` Ele tem ${formatMoney(balance)} de crédito.`}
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
          <PaymentFields
            methods={toOptions(balance > 0 ? ["CLIENT_CREDIT", ...MONEY_METHODS] : MONEY_METHODS)}
            amount={sale.balance}
            creditBalance={balance}
            error={mutation.error}
          />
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
