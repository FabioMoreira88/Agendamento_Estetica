"use client";

import { createSupplier, updateSupplier, type Supplier } from "@agendamento-estetica/api-client";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useId } from "react";
import { toast } from "sonner";
import { FormError, text, TextAreaField, TextField } from "@/components/form";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Label } from "@/components/ui/label";

export function SupplierDialog({ supplier, onClose }: { supplier?: Supplier; onClose: () => void }) {
  const queryClient = useQueryClient();
  const id = useId();
  const mutation = useMutation({
    mutationFn: async (form: FormData) => {
      const body = {
        name: text(form, "name"),
        document: text(form, "document") || undefined,
        phone: text(form, "phone") || undefined,
        email: text(form, "email") || undefined,
        notes: text(form, "notes") || undefined,
      };
      if (supplier) {
        await updateSupplier({
          path: { id: supplier.id },
          body: { ...body, version: supplier.version, active: form.has("active") },
          throwOnError: true,
        });
      } else {
        await createSupplier({ body, throwOnError: true });
      }
    },
    onSuccess: () => {
      toast.success(supplier ? "Fornecedor salvo" : "Fornecedor cadastrado");
      onClose();
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["payables"] }),
  });

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>{supplier ? "Editar fornecedor" : "Novo fornecedor"}</DialogTitle>
          <DialogDescription>Só o nome é obrigatório.</DialogDescription>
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
            label="Nome"
            name="name"
            maxLength={120}
            required
            defaultValue={supplier?.name}
            error={mutation.error}
          />
          <TextField
            label="CNPJ ou CPF"
            name="document"
            maxLength={20}
            defaultValue={supplier?.document}
            error={mutation.error}
          />
          <div className="grid items-start gap-4 sm:grid-cols-2">
            <TextField
              label="Telefone"
              name="phone"
              type="tel"
              maxLength={20}
              defaultValue={supplier?.phone}
              error={mutation.error}
            />
            <TextField
              label="E-mail"
              name="email"
              type="email"
              maxLength={254}
              defaultValue={supplier?.email}
              error={mutation.error}
            />
          </div>
          <TextAreaField
            label="Observações"
            name="notes"
            defaultValue={supplier?.notes}
            maxLength={500}
            error={mutation.error}
          />
          {supplier && (
            <div className="flex items-center gap-2">
              <Checkbox id={`${id}-active`} name="active" defaultChecked={supplier.active} />
              <Label htmlFor={`${id}-active`} className="font-normal">
                Ativo. Desativado, não aparece em novas despesas.
              </Label>
            </div>
          )}
          <FormError error={mutation.error} />
          <DialogFooter>
            <Button type="button" variant="outline" onClick={onClose}>
              Voltar
            </Button>
            <Button type="submit" disabled={mutation.isPending}>
              Salvar fornecedor
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
