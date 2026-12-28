"use client";

import { listDepositPolicies, registerDeposit, type Appointment } from "@agendamento-estetica/api-client";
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
import { describePolicy } from "@/lib/sales";

export function DepositDialog({ appointment, onClose }: { appointment: Appointment; onClose: () => void }) {
  const queryClient = useQueryClient();
  // O mesmo código em cada tentativa deste diálogo impede o registro em dobro.
  const [requestId] = useState(() => crypto.randomUUID());
  const policies = useQuery({
    queryKey: ["deposit-policies"],
    queryFn: async () => (await listDepositPolicies({ throwOnError: true })).data,
  });
  const policy = policies.data?.find(({ unit }) => unit.id === appointment.unit.id);
  const mutation = useMutation({
    mutationFn: (form: FormData) =>
      registerDeposit({
        body: { requestId, appointmentId: appointment.id, ...readPayment(form) },
        throwOnError: true,
      }),
    onSuccess: () => {
      toast.success("Sinal registrado");
      onClose();
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["deposits"] }),
  });

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>Receber sinal</DialogTitle>
          <DialogDescription>
            O total do atendimento é {formatMoney(appointment.totalPrice)}. O sinal entra na conta quando o cliente
            chegar.
          </DialogDescription>
        </DialogHeader>
        {policy && (
          <p className="rounded-md bg-muted p-3 text-sm">
            <strong className="font-medium">Avise o cliente antes de receber:</strong> {describePolicy(policy.noticeHours)}
          </p>
        )}
        <form
          method="post"
          autoComplete="off"
          className="grid gap-4"
          onSubmit={(event) => {
            event.preventDefault();
            mutation.mutate(new FormData(event.currentTarget));
          }}
        >
          <PaymentFields methods={toOptions(MONEY_METHODS)} error={mutation.error} />
          <FormError error={mutation.error} />
          <DialogFooter>
            <Button type="button" variant="outline" onClick={onClose}>
              Voltar
            </Button>
            <Button type="submit" disabled={mutation.isPending}>
              Registrar sinal
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
