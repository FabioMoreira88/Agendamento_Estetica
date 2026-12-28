"use client";

import { reverseStockEntry, type StockMovement } from "@agendamento-estetica/api-client";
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

export function ReverseDialog({ movement, onClose }: { movement: StockMovement; onClose: () => void }) {
  const queryClient = useQueryClient();
  const mutation = useMutation({
    mutationFn: (form: FormData) =>
      reverseStockEntry({
        path: { operationId: movement.operationId },
        body: { reason: text(form, "reason") },
        throwOnError: true,
      }),
    onSuccess: () => {
      toast.success("Entrada desfeita");
      onClose();
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["stock"] }),
  });

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>Desfazer entrada?</DialogTitle>
          <DialogDescription>
            Desfaz tudo o que foi registrado junto, inclusive outros produtos. O saldo e o custo médio voltam ao que eram,
            e as duas movimentações continuam no histórico.
          </DialogDescription>
        </DialogHeader>
        <form
          method="post"
          autoComplete="off"
          className="grid grid-cols-1 gap-4"
          onSubmit={(event) => {
            event.preventDefault();
            mutation.mutate(new FormData(event.currentTarget));
          }}
        >
          <TextAreaField label="Motivo" name="reason" maxLength={300} required error={mutation.error} />
          <FormError error={mutation.error} />
          <DialogFooter>
            <Button type="button" variant="outline" onClick={onClose}>
              Voltar
            </Button>
            <Button type="submit" disabled={mutation.isPending}>
              Desfazer
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
