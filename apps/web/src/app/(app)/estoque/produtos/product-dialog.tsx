"use client";

import {
  createProduct,
  updateProduct,
  type Product,
  type ProductCategory,
} from "@agendamento-estetica/api-client";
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
import { MEASURE_LABELS, type MeasureUnit } from "@/lib/labels";

export function ProductDialog({
  product,
  categories,
  onManageCategories,
  onClose,
}: {
  product?: Product;
  categories: ProductCategory[];
  onManageCategories: () => void;
  onClose: () => void;
}) {
  const queryClient = useQueryClient();
  const id = useId();
  const options = categories.filter((category) => category.active || category.id === product?.category.id);
  const mutation = useMutation({
    mutationFn: async (form: FormData) => {
      const body = {
        name: text(form, "name"),
        categoryId: text(form, "categoryId"),
        measure: text(form, "measure") as MeasureUnit,
        tracksLots: form.has("tracksLots"),
      };
      if (product) {
        await updateProduct({
          path: { id: product.id },
          body: { ...body, version: product.version, active: form.has("active") },
          throwOnError: true,
        });
      } else {
        await createProduct({ body, throwOnError: true });
      }
    },
    onSuccess: () => {
      toast.success("Produto salvo");
      onClose();
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["stock"] }),
  });

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>{product ? "Editar produto" : "Novo produto"}</DialogTitle>
          <DialogDescription>A medida não muda depois da primeira movimentação.</DialogDescription>
        </DialogHeader>
        {options.length === 0 ? (
          <div className="grid gap-4">
            <p className="text-muted-foreground">Cadastre uma categoria antes do primeiro produto.</p>
            <Button className="justify-self-start" onClick={onManageCategories}>
              Cadastrar categoria
            </Button>
          </div>
        ) : (
        <form
          method="post"
          autoComplete="off"
          className="grid grid-cols-1 gap-4"
          onSubmit={(event) => {
            event.preventDefault();
            mutation.mutate(new FormData(event.currentTarget));
          }}
        >
          <TextField label="Nome" name="name" maxLength={120} required defaultValue={product?.name} error={mutation.error} />
          <SelectField
            label="Categoria"
            name="categoryId"
            placeholder="Escolha"
            required
            defaultValue={product?.category.id}
            options={options.map((category) => ({ value: category.id, label: category.name }))}
            error={mutation.error}
          />
          <SelectField
            label="Medida"
            name="measure"
            hint="Use mililitro ou grama quando um serviço gasta só parte da embalagem"
            defaultValue={product?.measure ?? "UNIT"}
            options={Object.entries(MEASURE_LABELS).map(([value, label]) => ({ value, label }))}
            error={mutation.error}
          />
          <div className="flex items-center gap-2">
            <Checkbox id={`${id}-lots`} name="tracksLots" defaultChecked={product?.tracksLots} />
            <Label htmlFor={`${id}-lots`} className="font-normal">
              Pedir a validade em cada entrada
            </Label>
          </div>
          {product && (
            <div className="flex items-center gap-2">
              <Checkbox id={`${id}-active`} name="active" defaultChecked={product.active} />
              <Label htmlFor={`${id}-active`} className="font-normal">
                Ativo. Para desativar, o saldo precisa estar zerado.
              </Label>
            </div>
          )}
          <FormError error={mutation.error} />
          <DialogFooter>
            <Button type="button" variant="outline" onClick={onClose}>
              Cancelar
            </Button>
            <Button type="submit" disabled={mutation.isPending}>
              Salvar produto
            </Button>
          </DialogFooter>
        </form>
        )}
      </DialogContent>
    </Dialog>
  );
}
