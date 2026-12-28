"use client";

import { cancelPayable, type Payable } from "@agendamento-estetica/api-client";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useId } from "react";
import { toast } from "sonner";
import { FormError, text, TextAreaField } from "@/components/form";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Checkbox } from "@/components/ui/checkbox";
import { Label } from "@/components/ui/label";

export function CancelDialog({ payable, onClose }: { payable: Payable; onClose: () => void }) {
  const queryClient = useQueryClient();
  const id = useId();
  const mutation = useMutation({
    mutationFn: (form: FormData) =>
      cancelPayable({
        path: { id: payable.id },
        body: { reason: text(form, "reason"), includeFollowing: form.has("includeFollowing") },
        throwOnError: true,
      }),
    onSuccess: () => {
      toast.success("Conta cancelada");
      onClose();
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["payables"] }),
  });

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>Cancelar esta conta?</DialogTitle>
          <DialogDescription>
            Ela deixa de contar no que há para pagar, e isso não pode ser desfeito. O registro continua na lista de canceladas.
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
          {payable.position < payable.months && (
            <div className="flex items-center gap-2">
              <Checkbox id={`${id}-following`} name="includeFollowing" />
              <Label htmlFor={`${id}-following`} className="font-normal">
                Cancelar também as próximas, dos meses seguintes
              </Label>
            </div>
          )}
          <TextAreaField label="Motivo" name="reason" maxLength={300} required error={mutation.error} />
          <FormError error={mutation.error} />
          <DialogFooter>
            <Button type="button" variant="outline" onClick={onClose}>
              Voltar
            </Button>
            <Button type="submit" disabled={mutation.isPending}>
              Cancelar conta
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
