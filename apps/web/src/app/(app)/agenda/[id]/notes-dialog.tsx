"use client";

import { updateAppointment, type Appointment } from "@agendamento-estetica/api-client";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { FormError, text, TextAreaField } from "@/components/form";
import { Button } from "@/components/ui/button";
import { Dialog, DialogContent, DialogFooter, DialogHeader, DialogTitle } from "@/components/ui/dialog";

export function NotesDialog({ appointment, onClose }: { appointment: Appointment; onClose: () => void }) {
  const queryClient = useQueryClient();
  const mutation = useMutation({
    mutationFn: (form: FormData) =>
      updateAppointment({
        path: { id: appointment.id },
        body: { version: appointment.version, notes: text(form, "notes") },
        throwOnError: true,
      }),
    onSuccess: () => {
      toast.success("Observações salvas");
      onClose();
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["appointments"] }),
  });

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent aria-describedby={undefined}>
        <DialogHeader>
          <DialogTitle>Observações do atendimento</DialogTitle>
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
            label="Observações"
            name="notes"
            hint="A equipe vê, então não escreva dados de saúde."
            defaultValue={appointment.notes}
            maxLength={1000}
            error={mutation.error}
          />
          <FormError error={mutation.error} />
          <DialogFooter>
            <Button type="button" variant="outline" onClick={onClose}>
              Cancelar
            </Button>
            <Button type="submit" disabled={mutation.isPending}>
              Salvar
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
