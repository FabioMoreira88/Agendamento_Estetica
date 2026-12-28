"use client";

import { createExpenseCategory, updateExpenseCategory, type ExpenseCategory } from "@agendamento-estetica/api-client";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useId } from "react";
import { toast } from "sonner";
import { FormError, SelectField, text, TextField } from "@/components/form";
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
import { EXPENSE_KIND_LABELS, type ExpenseKind } from "@/lib/labels";

export function CategoryDialog({ category, onClose }: { category?: ExpenseCategory; onClose: () => void }) {
  const queryClient = useQueryClient();
  const id = useId();
  const mutation = useMutation({
    mutationFn: async (form: FormData) => {
      const body = { name: text(form, "name"), kind: text(form, "kind") as ExpenseKind };
      if (category) {
        await updateExpenseCategory({
          path: { id: category.id },
          body: { ...body, version: category.version, active: form.has("active") },
          throwOnError: true,
        });
      } else {
        await createExpenseCategory({ body, throwOnError: true });
      }
    },
    onSuccess: () => {
      toast.success(category ? "Categoria salva" : "Categoria criada");
      onClose();
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["payables"] }),
  });

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>{category ? "Editar categoria" : "Nova categoria"}</DialogTitle>
          <DialogDescription>O tipo separa as despesas nos indicadores.</DialogDescription>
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
            maxLength={80}
            required
            defaultValue={category?.name}
            error={mutation.error}
          />
          <SelectField
            label="Tipo"
            name="kind"
            hint="Fixa não depende do movimento, como o aluguel. Variável cresce com os atendimentos, como os produtos."
            defaultValue={category?.kind ?? "FIXED"}
            options={Object.entries(EXPENSE_KIND_LABELS).map(([value, label]) => ({ value, label }))}
            error={mutation.error}
          />
          {category && (
            <div className="flex items-center gap-2">
              <Checkbox id={`${id}-active`} name="active" defaultChecked={category.active} />
              <Label htmlFor={`${id}-active`} className="font-normal">
                Ativa. Desativada, não aparece em novas despesas.
              </Label>
            </div>
          )}
          <FormError error={mutation.error} />
          <DialogFooter>
            <Button type="button" variant="outline" onClick={onClose}>
              Voltar
            </Button>
            <Button type="submit" disabled={mutation.isPending}>
              Salvar categoria
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
