"use client";

import { justifyCashDifference, type CashSession } from "@agendamento-estetica/api-client";
import { useMutation, useQueryClient } from "@tanstack/react-query";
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
import { describeDifference } from "@/lib/cash";

export function JustifyDialog({ session, onClose }: { session: CashSession; onClose: () => void }) {
  const queryClient = useQueryClient();
  const mutation = useMutation({
    mutationFn: (form: FormData) =>
      justifyCashDifference({
        path: { id: session.id },
        body: { reason: text(form, "reason") },
        throwOnError: true,
      }),
    onSuccess: () => {
      toast.success("Justificativa registrada");
      onClose();
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["cash"] }),
  });

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>Justificar diferença</DialogTitle>
          <DialogDescription>
            {describeDifference(session.difference ?? 0)}. A justificativa não pode ser mudada depois.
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
          <TextAreaField label="Justificativa" name="reason" maxLength={300} required error={mutation.error} />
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
