"use client";

import {
  createResource,
  updateResource,
  type CatalogLabel,
  type Resource,
  type UnitSummary,
} from "@agendamento-estetica/api-client";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { FormError, SelectField, text, TextField } from "@/components/form";
import { Button } from "@/components/ui/button";
import { Dialog, DialogContent, DialogFooter, DialogHeader, DialogTitle } from "@/components/ui/dialog";

export function ResourceDialog({
  resource,
  units,
  defaultUnitId,
  types,
  onClose,
}: {
  resource?: Resource;
  units: UnitSummary[];
  defaultUnitId?: string;
  types: CatalogLabel[];
  onClose: () => void;
}) {
  const queryClient = useQueryClient();
  const mutation = useMutation({
    mutationFn: async (form: FormData) => {
      const name = text(form, "name");
      if (resource) {
        await updateResource({ path: { id: resource.id }, body: { name, version: resource.version }, throwOnError: true });
      } else {
        await createResource({
          body: { name, unitId: text(form, "unitId"), typeId: text(form, "typeId") },
          throwOnError: true,
        });
      }
    },
    onSuccess: () => {
      toast.success("Cadastro salvo");
      onClose();
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["resources"] }),
  });

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent aria-describedby={undefined}>
        <DialogHeader>
          <DialogTitle>{resource ? `Editar ${resource.name}` : "Nova sala ou equipamento"}</DialogTitle>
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
            hint={resource ? undefined : "Como a equipe chama, por exemplo Sala 1"}
            defaultValue={resource?.name}
            maxLength={80}
            required
            error={mutation.error}
          />
          {!resource && (
            <>
              <SelectField
                label="Tipo"
                name="typeId"
                placeholder="Escolha"
                required
                options={types.map(({ id, name }) => ({ value: id, label: name }))}
                error={mutation.error}
              />
              <SelectField
                label="Unidade"
                name="unitId"
                placeholder="Escolha"
                defaultValue={units.length === 1 ? units[0]?.id : defaultUnitId}
                required
                options={units.map(({ id, name }) => ({ value: id, label: name }))}
                error={mutation.error}
              />
            </>
          )}
          <FormError error={mutation.error} />
          <DialogFooter>
            <Button type="button" variant="outline" onClick={onClose}>
              Cancelar
            </Button>
            <Button type="submit" disabled={mutation.isPending}>
              Salvar
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
