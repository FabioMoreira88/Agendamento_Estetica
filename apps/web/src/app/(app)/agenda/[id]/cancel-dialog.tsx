"use client";

import { changeAppointmentStatus, type Appointment } from "@agendamento-estetica/api-client";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { FormError, SelectField, text, TextAreaField } from "@/components/form";
import { Button } from "@/components/ui/button";
import { Dialog, DialogContent, DialogFooter, DialogHeader, DialogTitle } from "@/components/ui/dialog";

import { formatMoney } from "@/lib/format";
import { CANCELLED_BY_LABELS, type CancelledBy } from "@/lib/labels";
import { useDeposits } from "./use-deposits";

const CANCELLED_BY = Object.entries(CANCELLED_BY_LABELS).map(([value, label]) => ({ value, label }));

export function CancelDialog({ appointment, onClose }: { appointment: Appointment; onClose: () => void }) {
  const queryClient = useQueryClient();
  const held = useDeposits(appointment).data?.filter(({ status }) => status === "HELD") ?? [];
  const mutation = useMutation({
    mutationFn: (form: FormData) =>
      changeAppointmentStatus({
        path: { id: appointment.id },
        body: {
          version: appointment.version,
          status: "CANCELLED",
          reason: text(form, "reason"),
          cancelledBy: text(form, "cancelledBy") as CancelledBy,
        },
        throwOnError: true,
      }),
    onSuccess: () => {
      toast.success("Agendamento cancelado");
      onClose();
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["appointments"] }),
  });

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent aria-describedby={undefined}>
        <DialogHeader>
          <DialogTitle>Cancelar o atendimento de {appointment.client.name}?</DialogTitle>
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
          {held.length > 0 && (
            <div className="rounded-md bg-muted p-3 text-sm">
              {held.map(({ id, amount, cancellable }) => (
                <p key={id}>
                  Sinal de {formatMoney(amount)}:{" "}
                  {cancellable
                    ? "vira crédito do cliente, porque ainda está no prazo."
                    : "fica com o estabelecimento se o cliente cancelou, porque o prazo já passou."}
                </p>
              ))}
            </div>
          )}
          <SelectField
            label="Quem cancelou"
            name="cancelledBy"
            placeholder="Escolha"
            required
            options={CANCELLED_BY}
            error={mutation.error}
          />
          <TextAreaField
            label="Motivo"
            name="reason"
            hint="O cliente lê este motivo no aplicativo. Não escreva dados de saúde."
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
              Cancelar agendamento
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
