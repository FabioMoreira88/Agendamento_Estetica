"use client";

import { createService, updateService, type CatalogLabel, type Service } from "@agendamento-estetica/api-client";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useId, useState } from "react";
import { toast } from "sonner";
import { FormError, SelectField, text, TextAreaField, TextField } from "@/components/form";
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
import { MONEY_PATTERN, parseMoney, toMoneyInput } from "@/lib/format";
import { COMMISSION_LABELS, type CommissionType } from "@/lib/labels";

const NO_COMMISSION = "NONE";
const MONEY = { inputMode: "decimal", pattern: MONEY_PATTERN, title: "Exemplo: 149,90", maxLength: 13 } as const;

export function ServiceDialog({
  service,
  categories,
  types,
  onManageCategories,
  onClose,
}: {
  service?: Service;
  categories: CatalogLabel[];
  types: CatalogLabel[];
  onManageCategories: () => void;
  onClose: () => void;
}) {
  const queryClient = useQueryClient();
  const id = useId();
  const [commission, setCommission] = useState<string>(service?.costs?.commissionType ?? NO_COMMISSION);
  const required = new Set(service?.resourceTypes.map((type) => type.id));
  const categoryOptions = categories.filter(({ id, active }) => active || id === service?.category.id);
  const typeOptions = types.filter(({ id, active }) => active || required.has(id));

  const mutation = useMutation({
    mutationFn: async (form: FormData) => {
      const body = {
        name: text(form, "name"),
        categoryId: text(form, "categoryId"),
        description: text(form, "description"),
        durationMinutes: Number(text(form, "durationMinutes")),
        bufferMinutes: Number(text(form, "bufferMinutes")),
        price: parseMoney(text(form, "price")) ?? 0,
        costs: {
          estimatedCost: parseMoney(text(form, "costs.estimatedCost")),
          commissionType: commission === NO_COMMISSION ? undefined : (commission as CommissionType),
          commissionValue: parseMoney(text(form, "costs.commissionValue")),
        },
        resourceTypeIds: form.getAll("resourceTypeIds").map(String),
      };
      if (service) {
        await updateService({
          path: { id: service.id },
          body: { ...body, version: service.version },
          throwOnError: true,
        });
      } else {
        await createService({ body, throwOnError: true });
      }
    },
    onSuccess: () => {
      toast.success(service ? "Serviço salvo" : "Serviço criado");
      onClose();
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["services"] }),
  });

  if (categoryOptions.length === 0) {
    return (
      <Dialog open onOpenChange={(open) => !open && onClose()}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Crie uma categoria primeiro</DialogTitle>
            <DialogDescription>
              Todo serviço fica em uma categoria, como Tratamentos faciais ou Massagens.
            </DialogDescription>
          </DialogHeader>
          <DialogFooter>
            <Button onClick={onManageCategories}>Criar categoria</Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    );
  }

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto sm:max-w-2xl" aria-describedby={undefined}>
        <DialogHeader>
          <DialogTitle>{service ? `Editar ${service.name}` : "Novo serviço"}</DialogTitle>
        </DialogHeader>
        <form
          method="post"
          autoComplete="off"
          className="grid gap-4 sm:grid-cols-6"
          onSubmit={(event) => {
            event.preventDefault();
            mutation.mutate(new FormData(event.currentTarget));
          }}
        >
          <TextField
            className="sm:col-span-4"
            label="Nome"
            name="name"
            defaultValue={service?.name}
            maxLength={120}
            required
            error={mutation.error}
          />
          <SelectField
            className="sm:col-span-2"
            label="Categoria"
            name="categoryId"
            placeholder="Escolha"
            defaultValue={service?.category.id}
            required
            options={categoryOptions.map(({ id, name }) => ({ value: id, label: name }))}
            error={mutation.error}
          />
          <TextField
            className="sm:col-span-2"
            label="Duração em minutos"
            name="durationMinutes"
            type="number"
            min={5}
            max={720}
            defaultValue={service?.durationMinutes}
            required
            error={mutation.error}
          />
          <TextField
            className="sm:col-span-2"
            label="Intervalo depois"
            name="bufferMinutes"
            type="number"
            min={0}
            max={240}
            hint="Minutos para limpar e preparar"
            defaultValue={service?.bufferMinutes ?? 0}
            required
            error={mutation.error}
          />
          <TextField
            className="sm:col-span-2"
            label="Preço em reais"
            name="price"
            {...MONEY}
            defaultValue={toMoneyInput(service?.price)}
            required
            error={mutation.error}
          />
          <SelectField
            className="sm:col-span-2"
            label="Comissão"
            name="commissionType"
            defaultValue={commission}
            onValueChange={setCommission}
            options={[
              { value: NO_COMMISSION, label: "Sem comissão" },
              ...Object.entries(COMMISSION_LABELS).map(([value, label]) => ({ value, label })),
            ]}
          />
          {commission !== NO_COMMISSION && (
            <TextField
              className="sm:col-span-2"
              label={commission === "PERCENT" ? "Comissão em %" : "Comissão em reais"}
              name="costs.commissionValue"
              {...MONEY}
              title={commission === "PERCENT" ? "Exemplo: 40" : MONEY.title}
              defaultValue={service?.costs?.commissionValue?.toLocaleString("pt-BR")}
              required
              error={mutation.error}
            />
          )}
          <TextField
            className="sm:col-span-2"
            label="Custo estimado em reais"
            name="costs.estimatedCost"
            {...MONEY}
            hint="Opcional. Só quem edita vê."
            defaultValue={toMoneyInput(service?.costs?.estimatedCost)}
            error={mutation.error}
          />
          <TextAreaField
            className="sm:col-span-6"
            label="Descrição"
            name="description"
            defaultValue={service?.description}
            maxLength={2000}
            error={mutation.error}
          />
          <fieldset className="sm:col-span-6">
            <legend className="mb-1.5 text-sm font-medium">O que este serviço ocupa</legend>
            {typeOptions.length === 0 ? (
              <p className="text-sm text-muted-foreground">
                Se ele precisar de sala ou equipamento, cadastre antes os tipos em Salas e equipamentos.
              </p>
            ) : (
              <div className="flex flex-wrap gap-x-6 gap-y-2">
                {typeOptions.map((type) => (
                  <div key={type.id} className="flex items-center gap-2">
                    <Checkbox
                      id={`${id}-${type.id}`}
                      name="resourceTypeIds"
                      value={type.id}
                      defaultChecked={required.has(type.id)}
                    />
                    <Label htmlFor={`${id}-${type.id}`} className="font-normal">
                      {type.name}
                    </Label>
                  </div>
                ))}
              </div>
            )}
          </fieldset>
          {mutation.isError && (
            <div className="sm:col-span-6">
              <FormError error={mutation.error} />
            </div>
          )}
          <DialogFooter className="sm:col-span-6">
            <Button type="button" variant="outline" onClick={onClose}>
              Cancelar
            </Button>
            <Button type="submit" disabled={mutation.isPending}>
              {service ? "Salvar serviço" : "Criar serviço"}
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
