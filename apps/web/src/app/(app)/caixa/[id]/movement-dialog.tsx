"use client";

import { registerCashMovement, type CashMovementRequest, type CashSession } from "@agendamento-estetica/api-client";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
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
import { MONEY_INPUT, parseMoney } from "@/lib/format";

const TEXTS = {
  SUPPLY: {
    title: "Registrar suprimento",
    description: "Dinheiro que você coloca no caixa, como troco.",
    done: "Suprimento registrado",
  },
  WITHDRAWAL: {
    title: "Registrar sangria",
    description: "Dinheiro que você retira do caixa, como para depositar no banco.",
    done: "Sangria registrada",
  },
};

export function MovementDialog({
  session,
  type,
  onClose,
}: {
  session: CashSession;
  type: CashMovementRequest["type"];
  onClose: () => void;
}) {
  const queryClient = useQueryClient();
  // O mesmo código em cada tentativa deste diálogo impede o registro em dobro.
  const [requestId] = useState(() => crypto.randomUUID());
  const texts = TEXTS[type];
  const mutation = useMutation({
    mutationFn: (form: FormData) =>
      registerCashMovement({
        path: { id: session.id },
        body: { requestId, type, amount: parseMoney(text(form, "amount")) ?? 0, reason: text(form, "reason") },
        throwOnError: true,
      }),
    onSuccess: () => {
      toast.success(texts.done);
      onClose();
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["cash"] }),
  });

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>{texts.title}</DialogTitle>
          <DialogDescription>{texts.description} O registro não pode ser desfeito.</DialogDescription>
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
          <TextField label="Valor em reais" name="amount" {...MONEY_INPUT} required error={mutation.error} />
          <TextAreaField label="Motivo" name="reason" maxLength={300} required error={mutation.error} />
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
