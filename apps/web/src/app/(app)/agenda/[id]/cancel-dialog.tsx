"use client";

import { changeAppointmentStatus, type Appointment } from "@agendamento-estetica/api-client";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { FormError, text, TextAreaField } from "@/components/form";
import { Button } from "@/components/ui/button";
import { Dialog, DialogContent, DialogFooter, DialogHeader, DialogTitle } from "@/components/ui/dialog";

export function CancelDialog({ appointment, onClose }: { appointment: Appointment; onClose: () => void }) {
  const queryClient = useQueryClient();
  const mutation = useMutation({
    mutationFn: (form: FormData) =>
      changeAppointmentStatus({
        path: { id: appointment.id },
        body: { version: appointment.version, status: "CANCELLED", reason: text(form, "reason") },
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
          <TextAreaField
            label="Motivo"
            name="reason"
            hint="Fica no histórico do atendimento. Não escreva dados de saúde."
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
