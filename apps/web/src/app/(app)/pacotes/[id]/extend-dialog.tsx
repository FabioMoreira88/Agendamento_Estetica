"use client";

import { extendPackage, type ClientPackage } from "@agendamento-estetica/api-client";
import { useMutation, useQueryClient } from "@tanstack/react-query";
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
import { formatPlainDate } from "@/lib/format";

export function ExtendDialog({ sold, onClose }: { sold: ClientPackage; onClose: () => void }) {
  const queryClient = useQueryClient();
  const mutation = useMutation({
    mutationFn: (form: FormData) =>
      extendPackage({
        path: { id: sold.id },
        body: { version: sold.version, expiresOn: text(form, "expiresOn"), reason: text(form, "reason") },
        throwOnError: true,
      }),
    onSuccess: () => {
      toast.success("Pacote prorrogado");
      onClose();
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["packages"] }),
  });

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>Prorrogar pacote</DialogTitle>
          <DialogDescription>A validade atual é {formatPlainDate(sold.expiresOn)}.</DialogDescription>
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
          <TextField label="Nova validade" name="expiresOn" type="date" required error={mutation.error} />
          <TextAreaField label="Motivo" name="reason" maxLength={300} required error={mutation.error} />
          <FormError error={mutation.error} />
          <DialogFooter>
            <Button type="button" variant="outline" onClick={onClose}>
              Voltar
            </Button>
            <Button type="submit" disabled={mutation.isPending}>
              Prorrogar
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
