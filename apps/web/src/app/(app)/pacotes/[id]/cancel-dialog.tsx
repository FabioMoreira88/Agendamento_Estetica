"use client";

import { cancelPackage, type ClientPackage, type PackageCancellationPreview } from "@agendamento-estetica/api-client";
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
import { formatMoney } from "@/lib/format";

export function CancelDialog({
  sold,
  preview,
  onClose,
}: {
  sold: ClientPackage;
  preview: PackageCancellationPreview;
  onClose: () => void;
}) {
  const queryClient = useQueryClient();
  const mutation = useMutation({
    mutationFn: (form: FormData) =>
      cancelPackage({
        path: { id: sold.id },
        body: { version: sold.version, expectedCredit: preview.credit, reason: text(form, "reason") },
        throwOnError: true,
      }),
    onSuccess: () => {
      toast.success("Pacote cancelado");
      onClose();
    },
    onSettled: () => {
      for (const key of ["packages", "sales", "credit"]) queryClient.invalidateQueries({ queryKey: [key] });
    },
  });

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>Cancelar este pacote?</DialogTitle>
          <DialogDescription>
            O cliente paga só as sessões que usou, pelo valor do pacote. Isso não pode ser desfeito.
          </DialogDescription>
        </DialogHeader>
        <dl className="grid gap-2 rounded-md bg-muted p-3 text-sm tabular-nums">
          <div className="flex justify-between gap-4">
            <dt>Sessões usadas</dt>
            <dd>{formatMoney(preview.used)}</dd>
          </div>
          <div className="flex justify-between gap-4">
            <dt>Já pago</dt>
            <dd>{formatMoney(sold.paid)}</dd>
          </div>
          <div className="flex justify-between gap-4 font-medium">
            <dt>{preview.owed > 0 ? "O cliente ainda deve" : "Vira crédito do cliente"}</dt>
            <dd>{formatMoney(preview.owed > 0 ? preview.owed : preview.credit)}</dd>
          </div>
        </dl>
        {preview.credit > 0 && (
          <p className="text-sm">Para devolver o crédito em dinheiro, abra o cadastro do cliente e escolha Devolver.</p>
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
          <TextAreaField
            label="Motivo"
            name="reason"
            maxLength={250}
            required
            hint="Aparece na conta e no extrato do crédito"
            error={mutation.error}
          />
          <FormError error={mutation.error} />
          <DialogFooter>
            <Button type="button" variant="outline" onClick={onClose}>
              Voltar
            </Button>
            <Button type="submit" disabled={mutation.isPending}>
              Cancelar pacote
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
