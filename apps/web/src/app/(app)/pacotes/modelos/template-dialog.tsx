"use client";

import {
  createPackageTemplate,
  listServices,
  updatePackageTemplate,
  type PackageTemplate,
  type UnitSummary,
} from "@agendamento-estetica/api-client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Plus, X } from "lucide-react";
import { useId, useState } from "react";
import { toast } from "sonner";
import { FormError, SelectField, text, TextField } from "@/components/form";
import { LoadError } from "@/components/page";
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
import { Skeleton } from "@/components/ui/skeleton";
import { MONEY_INPUT, parseMoney, toMoneyInput } from "@/lib/format";
import { everyPage } from "@/lib/pages";

type Row = { key: number; serviceId?: string; sessions?: number; price?: number };

const MAX_ROWS = 10;

/** @param units onde a pessoa pode cadastrar um pacote novo */
export function TemplateDialog({
  template,
  units,
  onClose,
}: {
  template?: PackageTemplate;
  units: UnitSummary[];
  onClose: () => void;
}) {
  const queryClient = useQueryClient();
  const id = useId();
  const [rows, setRows] = useState<Row[]>(
    () =>
      template?.items.map((item, key) => ({
        key,
        serviceId: item.service.id,
        sessions: item.sessions,
        price: item.price,
      })) ?? [{ key: 0 }],
  );
  const services = useQuery({
    queryKey: ["services", "names"],
    queryFn: () => everyPage((page) => listServices({ query: { active: true, page, size: 100 }, throwOnError: true })),
  });
  // Um serviço desativado continua no pacote que já o tinha.
  const options = new Map([
    ...(services.data ?? []).map((service) => [service.id, service.name] as const),
    ...(template?.items ?? []).map(({ service }) => [service.id, service.name] as const),
  ]);
  const mutation = useMutation({
    mutationFn: async (form: FormData) => {
      const body = {
        name: text(form, "name"),
        validityDays: Number(text(form, "validityDays")),
        items: rows.map(({ key }) => ({
          serviceId: text(form, `service-${key}`),
          sessions: Number(text(form, `sessions-${key}`)),
          price: parseMoney(text(form, `price-${key}`)) ?? 0,
        })),
      };
      if (template) {
        await updatePackageTemplate({
          path: { id: template.id },
          body: { ...body, version: template.version, active: form.has("active") },
          throwOnError: true,
        });
      } else {
        await createPackageTemplate({
          body: { ...body, unitId: units.length === 1 ? units[0]!.id : text(form, "unitId") },
          throwOnError: true,
        });
      }
    },
    onSuccess: () => {
      toast.success("Pacote salvo");
      onClose();
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["packages"] }),
  });

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>{template ? "Editar pacote" : "Novo pacote"}</DialogTitle>
          <DialogDescription>
            {template && `Oferecido em ${template.unit.name}. `}
            {!template && units.length === 1 && `Oferecido só em ${units[0]!.name}. `}O preço é o de todas as sessões do serviço, e não o de uma. Os pacotes já vendidos não mudam.
          </DialogDescription>
        </DialogHeader>
        {services.isError ? (
          <LoadError error={services.error} onRetry={() => services.refetch()} />
        ) : !services.data ? (
          <Skeleton className="h-64 w-full" />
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
          {!template && units.length > 1 && (
            <SelectField
              label="Unidade"
              name="unitId"
              placeholder="Escolha"
              hint="O pacote é vendido e usado só nesta unidade"
              required
              options={units.map(({ id, name }) => ({ value: id, label: name }))}
              error={mutation.error}
            />
          )}
          <TextField label="Nome" name="name" maxLength={80} required defaultValue={template?.name} error={mutation.error} />
          <TextField
            label="Validade em dias"
            name="validityDays"
            type="number"
            min={1}
            max={1825}
            required
            defaultValue={template?.validityDays ?? 180}
            hint="Contados a partir do dia da venda"
            error={mutation.error}
          />
          {rows.map((row, index) => (
            <fieldset key={row.key} className="grid min-w-0 grid-cols-1 gap-3 rounded-md border p-3 sm:grid-cols-2">
              <legend className="px-1 text-sm font-medium">Serviço {index + 1}</legend>
              <SelectField
                className="sm:col-span-2"
                label="Serviço"
                name={`service-${row.key}`}
                placeholder="Escolha"
                required
                defaultValue={row.serviceId}
                options={[...options].map(([value, label]) => ({ value, label }))}
              />
              <TextField
                label="Sessões"
                name={`sessions-${row.key}`}
                type="number"
                min={1}
                max={100}
                required
                defaultValue={row.sessions}
              />
              <TextField
                label="Preço de todas, em reais"
                name={`price-${row.key}`}
                {...MONEY_INPUT}
                required
                defaultValue={toMoneyInput(row.price)}
              />
              {rows.length > 1 && (
                <Button
                  type="button"
                  variant="ghost"
                  size="sm"
                  className="justify-self-start"
                  onClick={() => setRows(rows.filter(({ key }) => key !== row.key))}
                >
                  <X /> Tirar <span className="sr-only">o serviço {index + 1}</span>
                </Button>
              )}
            </fieldset>
          ))}
          {rows.length < MAX_ROWS && (
            <Button
              type="button"
              variant="outline"
              size="sm"
              className="justify-self-start"
              onClick={() => setRows([...rows, { key: Math.max(...rows.map(({ key }) => key)) + 1 }])}
            >
              <Plus /> Incluir outro serviço
            </Button>
          )}
          {template && (
            <div className="flex items-center gap-2">
              <Checkbox id={`${id}-active`} name="active" defaultChecked={template.active} />
              <Label htmlFor={`${id}-active`} className="font-normal">
                Pode ser vendido
              </Label>
            </div>
          )}
          <FormError error={mutation.error} />
          <DialogFooter>
            <Button type="button" variant="outline" onClick={onClose}>
              Cancelar
            </Button>
            <Button type="submit" disabled={mutation.isPending}>
              Salvar pacote
            </Button>
          </DialogFooter>
        </form>
        )}
      </DialogContent>
    </Dialog>
  );
}
