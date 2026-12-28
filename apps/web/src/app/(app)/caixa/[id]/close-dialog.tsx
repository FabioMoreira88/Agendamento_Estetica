"use client";

import { closeCashSession, type CashSession } from "@agendamento-estetica/api-client";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { FormError, text, TextField } from "@/components/form";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { MONEY_INPUT, parseMoney } from "@/lib/format";

export function CloseDialog({ session, onClose }: { session: CashSession; onClose: () => void }) {
  const queryClient = useQueryClient();
  const mutation = useMutation({
    mutationFn: (form: FormData) =>
      closeCashSession({
        path: { id: session.id },
        body: { countedAmount: parseMoney(text(form, "countedAmount")) ?? 0 },
        throwOnError: true,
      }),
    onSuccess: () => {
      toast.success("Caixa fechado");
      onClose();
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["cash"] }),
  });

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>Fechar caixa</DialogTitle>
          <DialogDescription>
            Conte todo o dinheiro do caixa, com o troco. O valor esperado aparece depois do fechamento, e a contagem não
            pode ser refeita.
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
            label="Dinheiro contado em reais"
            name="countedAmount"
            {...MONEY_INPUT}
            required
            error={mutation.error}
          />
          <FormError error={mutation.error} />
          <DialogFooter>
            <Button type="button" variant="outline" onClick={onClose}>
              Voltar
            </Button>
            <Button type="submit" disabled={mutation.isPending}>
              Fechar caixa
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
